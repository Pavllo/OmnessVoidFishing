package com.omnessempire.voidfishing.core;

import java.util.List;
import java.util.random.RandomGenerator;

/** Decides what is on the hook and turns a reel into booked rewards. No Bukkit types, so the simulation runs it as is. */
public final class Loot {
    /** Exactly one of money, item or special is set. */
    public record Outcome(long money, String item, int amount, EnchantId special) {
        public static Outcome ofMoney(long money) {
            return new Outcome(money, null, 0, null);
        }

        public static Outcome ofItem(String item, int amount) {
            return new Outcome(0, item, amount, null);
        }

        public static Outcome ofSpecial(EnchantId special) {
            return new Outcome(0, null, 0, special);
        }

        public Reward reward() {
            return item != null ? Reward.item(item, amount) : Reward.crowns(money);
        }
    }

    /** One hooked catch. It can be resolved a single time, whatever the caller does. */
    public static final class Catch {
        public Outcome outcome;
        private boolean deeper;
        private boolean resolved;

        public Catch(Outcome outcome) {
            this.outcome = outcome;
        }

        public boolean canGoDeeper() {
            return !deeper && !resolved && outcome.special == null;
        }
    }

    /**
     * @param base       money before Coin Magnet
     * @param bonus      money added by Coin Magnet
     * @param second     the extra Double Hook outcome, or null
     * @param pouch      Combo Reel pouch, or 0
     * @param total      everything that was booked
     * @param special    the challenge to open, or null
     */
    public record Result(Outcome outcome, long base, long bonus, Outcome second, long secondBonus, boolean precise,
                         int combo, long pouch, Reward total, EnchantId special) {}

    private final Balance balance;
    private final RandomGenerator random;

    public Loot(Balance balance, RandomGenerator random) {
        this.balance = balance;
        this.random = random;
    }

    public Outcome roll(PlayerData player) {
        List<EnchantId> specials = EnchantId.specials().stream().filter(e -> player.level(e) > 0).toList();
        double special = specials.isEmpty() ? 0 : balance.weightSpecial;
        double roll = random.nextDouble() * (balance.weightMoney + balance.weightItem + special);
        if (roll < special) return Outcome.ofSpecial(specials.get(random.nextInt(specials.size())));
        return rollCommon();
    }

    /** Money or an ordinary item, in their configured proportion. */
    public Outcome rollCommon() {
        if (random.nextDouble() * (balance.weightMoney + balance.weightItem) < balance.weightMoney) {
            return Outcome.ofMoney(random.nextLong(balance.moneyMin, balance.moneyMax + 1));
        }
        return rollItem();
    }

    public Outcome rollItem() {
        List<Balance.Item> drops = balance.drops();
        int roll = random.nextInt(drops.stream().mapToInt(Balance.Item::weight).sum());
        for (Balance.Item item : drops) {
            roll -= item.weight();
            if (roll < 0) return Outcome.ofItem(item.id(), random.nextInt(item.min(), item.max() + 1));
        }
        throw new AssertionError("unreachable");
    }

    public long value(Outcome outcome) {
        return outcome.item != null ? balance.items.get(outcome.item).value() * outcome.amount : outcome.money;
    }

    /** Lower and upper bound shown by Appraiser; exact at 100% accuracy. */
    public long[] estimate(PlayerData player, Outcome outcome) {
        double spread = 1 - balance.enchant(EnchantId.APPRAISER).value("accuracy", player.level(EnchantId.APPRAISER));
        long value = value(outcome);
        return new long[] {Math.max(0, Math.round(value * (1 - spread))), Math.round(value * (1 + spread))};
    }

    /** Appraiser's one gamble. Returns false when the catch is lost. */
    public boolean goDeeper(PlayerData player, Catch hooked) {
        if (!hooked.canGoDeeper()) throw new IllegalStateException("already gambled");
        hooked.deeper = true;
        Balance.Enchant appraiser = balance.enchant(EnchantId.APPRAISER);
        int level = player.level(EnchantId.APPRAISER);
        if (random.nextDouble() < appraiser.value("loss", level)) {
            hooked.resolved = true;
            return false;
        }
        double multiplier = appraiser.value("multiplier", level);
        Outcome o = hooked.outcome;
        hooked.outcome = o.item != null
                ? Outcome.ofItem(o.item, Math.max(o.amount + 1, (int) Math.round(o.amount * multiplier)))
                : Outcome.ofMoney(Math.max(o.money + 1, Math.round(o.money * multiplier)));
        return true;
    }

    public int preciseLengthMs(PlayerData player) {
        int level = player.level(EnchantId.COMBO_REEL);
        int bonus = level == 0 ? 0 : balance.enchant(EnchantId.COMBO_REEL).intValue("window-bonus-ms", level);
        return Math.min(balance.preciseLengthMs + bonus, balance.reelWindowMs - balance.preciseStartMs);
    }

    public boolean isPrecise(PlayerData player, long msSinceBite) {
        return msSinceBite >= balance.preciseStartMs && msSinceBite <= balance.preciseStartMs + preciseLengthMs(player);
    }

    /** Books the catch. Returns null if it was already resolved. */
    public Result resolve(PlayerData player, Catch hooked, boolean precise) {
        synchronized (player) {
            if (hooked.resolved) return null;
            hooked.resolved = true;
            Outcome outcome = hooked.outcome;
            Reward total = Reward.NONE;
            long bonus = 0;
            Outcome second = null;
            long secondBonus = 0;
            if (outcome.special == null) {
                bonus = magnet(player, outcome.money);
                total = outcome.reward().plus(Reward.crowns(bonus));
                int doubleHook = player.level(EnchantId.DOUBLE_HOOK);
                if (doubleHook > 0 && random.nextDouble() < balance.enchant(EnchantId.DOUBLE_HOOK).value("chance", doubleHook)) {
                    second = rollCommon();
                    secondBonus = magnet(player, second.money);
                    total = total.plus(second.reward()).plus(Reward.crowns(secondBonus));
                }
            }
            long shards = random.nextDouble() < balance.shardChance ? 1 : 0;
            if (precise && random.nextDouble() < balance.preciseShardChance) shards++;
            long pouch = 0;
            int comboLevel = player.level(EnchantId.COMBO_REEL);
            int combo = precise && comboLevel > 0 ? player.combo + 1 : 0;
            player.combo = combo;
            if (combo >= 5) {
                pouch = balance.enchant(EnchantId.COMBO_REEL).intValue("pouch", comboLevel);
                player.combo = 0;
            }
            total = total.plus(new Reward(pouch, shards, java.util.Map.of()));
            player.addStat("catches");
            if (precise) player.addStat("precise");
            Economy.grant(player, total);
            return new Result(outcome, outcome.money, bonus, second, secondBonus, precise, combo, pouch, total, outcome.special);
        }
    }

    /** A bonus of at least 1 so that every purchased level is visible on every money catch. */
    private long magnet(PlayerData player, long money) {
        int level = player.level(EnchantId.COIN_MAGNET);
        if (level == 0 || money == 0) return 0;
        double exact = money * balance.enchant(EnchantId.COIN_MAGNET).value("bonus", level);
        long whole = (long) exact;
        return Math.max(1, whole + (random.nextDouble() < exact - whole ? 1 : 0));
    }
}
