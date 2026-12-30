package com.omnessempire.voidfishing.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every balance-changing transaction. Each method checks everything first and then applies all of it,
 * so a failed call changes nothing. Player before island is the only lock order used.
 */
public final class Economy {
    public enum Status { OK, STALE, MAX_LEVEL, LOCKED, NO_CROWNS, NO_SHARDS, NO_ITEMS, NOT_MEMBER, NOT_DONE, EMPTY }

    /** Amounts are what was booked, or what is missing when status is NO_CROWNS / NO_SHARDS / NO_ITEMS. */
    public record Result(Status status, long crowns, long shards, Map<String, Integer> items) {
        public boolean ok() {
            return status == Status.OK;
        }

        static Result fail(Status status) {
            return new Result(status, 0, 0, Map.of());
        }
    }

    private final Balance balance;

    public Economy(Balance balance) {
        this.balance = balance;
    }

    public static void grant(PlayerData player, Reward reward) {
        synchronized (player) {
            player.crowns = Math.addExact(player.crowns, reward.crowns());
            player.shards = Math.addExact(player.shards, reward.shards());
            reward.items().forEach((item, amount) -> {
                player.storage.merge(item, amount, Math::addExact);
                player.discovered.add(item);
            });
        }
    }

    /** @param shownLevel level the buyer saw; a second click on an outdated menu is rejected as STALE */
    public Result buyEnchant(PlayerData player, EnchantId id, int shownLevel) {
        synchronized (player) {
            Balance.Enchant enchant = balance.enchant(id);
            int level = player.level(id);
            if (level != shownLevel) return Result.fail(Status.STALE);
            if (level >= enchant.maxLevel) return Result.fail(Status.MAX_LEVEL);
            if (player.stat("catches") < enchant.unlockCatches) return Result.fail(Status.LOCKED);
            long crowns = enchant.costCrowns(level + 1);
            long shards = enchant.costShards(level + 1);
            Result missing = missing(player, crowns, shards, Map.of());
            if (missing != null) return missing;
            player.crowns -= crowns;
            player.shards -= shards;
            player.enchants.put(id.id, level + 1);
            return new Result(Status.OK, crowns, shards, Map.of());
        }
    }

    /** What "sell everything" would sell: sellable items the player has not marked to keep. */
    public Map<String, Integer> sellable(PlayerData player) {
        synchronized (player) {
            Map<String, Integer> result = new LinkedHashMap<>();
            for (Balance.Item item : balance.items.values()) {
                int amount = player.count(item.id());
                if (amount > 0 && item.sellable() && !player.kept.contains(item.id())) result.put(item.id(), amount);
            }
            return result;
        }
    }

    public long value(Map<String, Integer> items) {
        return items.entrySet().stream().mapToLong(e -> balance.items.get(e.getKey()).value() * e.getValue()).sum();
    }

    /** Sells exactly the listed amounts, or nothing if the storage no longer holds them. */
    public Result sell(PlayerData player, Map<String, Integer> items) {
        synchronized (player) {
            if (items.isEmpty()) return Result.fail(Status.EMPTY);
            for (Map.Entry<String, Integer> e : items.entrySet()) {
                if (e.getValue() <= 0 || player.count(e.getKey()) < e.getValue()
                        || !balance.items.get(e.getKey()).sellable()) return Result.fail(Status.STALE);
            }
            long total = value(items);
            take(player, items);
            player.crowns = Math.addExact(player.crowns, total);
            return new Result(Status.OK, total, 0, Map.copyOf(items));
        }
    }

    public Result claimTask(PlayerData player, String taskId) {
        synchronized (player) {
            Balance.Task task = balance.tasks.get(taskId);
            if (task == null || player.claimedTasks.contains(taskId)) return Result.fail(Status.STALE);
            if (player.stat(task.stat()) < task.target()) return Result.fail(Status.NOT_DONE);
            player.claimedTasks.add(taskId);
            Reward reward = Reward.item(task.item(), task.amount());
            grant(player, reward);
            return new Result(Status.OK, 0, 0, reward.items());
        }
    }

    /** Installs frame, reel or motor. The third part starts the winch. */
    public Result installPart(PlayerData player, IslandData island, String partId) {
        synchronized (player) {
            synchronized (island) {
                if (!island.isMember(player.uuid)) return Result.fail(Status.NOT_MEMBER);
                Balance.Part part = balance.parts.get(partId);
                if (part == null || island.winchTier > 0 || island.winchParts.contains(partId)) return Result.fail(Status.STALE);
                Result missing = missing(player, part.crowns(), 0, part.items());
                if (missing != null) return missing;
                player.crowns -= part.crowns();
                take(player, part.items());
                island.winchParts.add(partId);
                if (island.winchParts.containsAll(balance.parts.keySet())) island.winchTier = 1;
                return new Result(Status.OK, part.crowns(), 0, part.items());
            }
        }
    }

    public Result upgradeWinch(PlayerData player, IslandData island, int shownTier) {
        synchronized (player) {
            synchronized (island) {
                if (!island.isMember(player.uuid)) return Result.fail(Status.NOT_MEMBER);
                if (island.winchTier != shownTier || shownTier < 1) return Result.fail(Status.STALE);
                if (shownTier >= balance.tiers.size()) return Result.fail(Status.MAX_LEVEL);
                Balance.Tier next = balance.tiers.get(shownTier);
                Result missing = missing(player, next.crowns(), 0, next.items());
                if (missing != null) return missing;
                player.crowns -= next.crowns();
                take(player, next.items());
                island.winchTier = next.level();
                return new Result(Status.OK, next.crowns(), 0, next.items());
            }
        }
    }

    /** Moves all whole Crowns from the island treasury to one member. A second collector finds it empty. */
    public Result collect(PlayerData player, IslandData island) {
        synchronized (player) {
            synchronized (island) {
                if (!island.isMember(player.uuid)) return Result.fail(Status.NOT_MEMBER);
                long crowns = island.treasuryCrowns();
                if (crowns == 0) return Result.fail(Status.EMPTY);
                island.treasuryMicros -= crowns * 1_000_000L;
                player.crowns = Math.addExact(player.crowns, crowns);
                return new Result(Status.OK, crowns, 0, Map.of());
            }
        }
    }

    public long ratePerHour(IslandData island) {
        return island.winchTier == 0 ? 0 : balance.tiers.get(Math.min(island.winchTier, balance.tiers.size()) - 1).crownsPerHour();
    }

    /** Adds production for time during which at least one member was present. Head count never matters. */
    public boolean produce(IslandData island, long elapsedMs, boolean memberPresent) {
        synchronized (island) {
            if (!memberPresent || island.winchTier == 0 || elapsedMs <= 0) return false;
            island.treasuryMicros += Math.round(ratePerHour(island) * (elapsedMs / 3_600_000.0) * 1_000_000.0);
            return true;
        }
    }

    /** A new token turns every earlier copy of the rod into an inert item, so nothing can be duplicated. */
    public static UUID issueRod(PlayerData player) {
        synchronized (player) {
            player.rodToken = UUID.randomUUID();
            return player.rodToken;
        }
    }

    private static Result missing(PlayerData player, long crowns, long shards, Map<String, Integer> items) {
        Map<String, Integer> lacking = new LinkedHashMap<>();
        items.forEach((item, amount) -> {
            if (player.count(item) < amount) lacking.put(item, amount - player.count(item));
        });
        long lackCrowns = Math.max(0, crowns - player.crowns);
        long lackShards = Math.max(0, shards - player.shards);
        if (!lacking.isEmpty()) return new Result(Status.NO_ITEMS, lackCrowns, lackShards, lacking);
        if (lackCrowns > 0) return new Result(Status.NO_CROWNS, lackCrowns, lackShards, Map.of());
        if (lackShards > 0) return new Result(Status.NO_SHARDS, 0, lackShards, Map.of());
        return null;
    }

    private static void take(PlayerData player, Map<String, Integer> items) {
        items.forEach((item, amount) -> player.storage.compute(item, (k, had) -> had - amount == 0 ? null : had - amount));
    }
}
