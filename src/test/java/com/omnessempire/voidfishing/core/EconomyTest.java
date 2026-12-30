package com.omnessempire.voidfishing.core;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.TestFiles;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class EconomyTest {
    private final Balance balance = TestFiles.balance();
    private final Economy economy = new Economy(balance);

    private static PlayerData rich() {
        PlayerData p = new PlayerData(UUID.randomUUID(), "Test");
        p.crowns = 10_000_000;
        p.shards = 1_000_000;
        p.stats.put("catches", 100_000L);
        p.stats.put("precise", 100_000L);
        return p;
    }

    private static IslandData island(PlayerData... members) {
        IslandData i = new IslandData();
        i.id = "test";
        i.owner = members[0].uuid;
        for (PlayerData m : members) i.members.put(m.uuid, m.name);
        return i;
    }

    /** Runs the same action many times at once and returns the results. */
    private static List<Economy.Result> race(List<Callable<Economy.Result>> actions) throws Exception {
        try (var pool = Executors.newFixedThreadPool(actions.size())) {
            CountDownLatch go = new CountDownLatch(1);
            var futures = new ArrayList<java.util.concurrent.Future<Economy.Result>>();
            for (var action : actions) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return action.call();
                }));
            }
            go.countDown();
            List<Economy.Result> results = new ArrayList<>();
            for (var f : futures) results.add(f.get());
            return results;
        }
    }

    @Test
    void everyEnchantCanBeBoughtToItsMaximumAndChargesTheShownPrice() {
        for (EnchantId id : EnchantId.values()) {
            PlayerData p = rich();
            Balance.Enchant e = balance.enchant(id);
            for (int level = 0; level < e.maxLevel; level++) {
                long crowns = p.crowns;
                long shards = p.shards;
                assertTrue(economy.buyEnchant(p, id, level).ok(), id + " " + level);
                assertEquals(level + 1, p.level(id));
                assertEquals(crowns - e.costCrowns(level + 1), p.crowns);
                assertEquals(shards - e.costShards(level + 1), p.shards);
            }
            assertEquals(Economy.Status.MAX_LEVEL, economy.buyEnchant(p, id, e.maxLevel).status());
        }
    }

    @Test
    void everyLevelOfEveryEnchantChangesSomethingBesidesThePrice() {
        for (EnchantId id : EnchantId.values()) {
            Balance.Enchant e = balance.enchant(id);
            for (int level = 2; level <= e.maxLevel; level++) {
                int l = level;
                assertTrue(e.keys().stream().filter(k -> !k.startsWith("cost-")).anyMatch(k -> e.value(k, l) != e.value(k, l - 1)), id + " " + level);
            }
        }
    }

    @Test
    void refusedPurchasesChangeNothingAndSayWhatIsMissing() {
        PlayerData p = new PlayerData(UUID.randomUUID(), "Poor");
        Balance.Enchant e = balance.enchant(EnchantId.COIN_MAGNET);
        p.crowns = e.costCrowns(1) - 35;
        p.shards = 500;
        Economy.Result r = economy.buyEnchant(p, EnchantId.COIN_MAGNET, 0);
        assertEquals(Economy.Status.NO_CROWNS, r.status());
        assertEquals(35, r.crowns());
        assertEquals(500, p.shards);
        p.crowns = 100_000;
        p.shards = 0;
        assertEquals(Economy.Status.NO_SHARDS, economy.buyEnchant(p, EnchantId.COIN_MAGNET, 0).status());
        assertEquals(100_000, p.crowns);
        assertEquals(Economy.Status.LOCKED, economy.buyEnchant(p, EnchantId.CARGO_WINCH, 0).status());
        assertTrue(p.enchants.isEmpty());
    }

    @Test
    void simultaneousPurchasesOfTheSameLevelChargeOnce() throws Exception {
        PlayerData p = rich();
        long before = p.crowns;
        List<Callable<Economy.Result>> clicks = new ArrayList<>();
        for (int i = 0; i < 16; i++) clicks.add(() -> economy.buyEnchant(p, EnchantId.DOUBLE_HOOK, 0));
        assertEquals(1, race(clicks).stream().filter(Economy.Result::ok).count());
        assertEquals(1, p.level(EnchantId.DOUBLE_HOOK));
        assertEquals(before - balance.enchant(EnchantId.DOUBLE_HOOK).costCrowns(1), p.crowns);
    }

    @Test
    void sellingPaysTheExactValueAndRespectsKeptAndPartItems() {
        PlayerData p = new PlayerData(UUID.randomUUID(), "Seller");
        Economy.grant(p, new Reward(0, 0, Map.of("copper_gear", 3, "void_amber", 2, "motor_part", 1, "relic_idol", 1)));
        p.kept.add("relic_idol");
        Map<String, Integer> all = economy.sellable(p);
        assertEquals(Map.of("copper_gear", 3, "void_amber", 2), all);
        assertTrue(economy.sell(p, all).ok());
        assertEquals(3 * balance.items.get("copper_gear").value() + 2 * balance.items.get("void_amber").value(), p.crowns);
        assertEquals(Economy.Status.STALE, economy.sell(p, all).status());
        assertEquals(Economy.Status.STALE, economy.sell(p, Map.of("motor_part", 1)).status());
        assertEquals(1, p.count("motor_part"));
        assertTrue(economy.sell(p, Map.of("relic_idol", 1)).ok());
        assertTrue(p.discovered.contains("relic_idol"), "selling keeps the discovery");
    }

    @Test
    void winchIsBuiltFromGuaranteedTasksThenUpgradedWithTheIndustrialMotor() {
        PlayerData p = rich();
        IslandData island = island(p);
        for (String task : balance.tasks.keySet()) {
            assertTrue(economy.claimTask(p, task).ok());
            assertEquals(Economy.Status.STALE, economy.claimTask(p, task).status());
        }
        assertTrue(p.count("motor_part") >= balance.parts.get("motor").items().get("motor_part"), "tasks alone must be enough");
        assertEquals(Economy.Status.NO_ITEMS, economy.installPart(p, island, "frame").status());
        balance.parts.values().forEach(part -> part.items().forEach((item, n) -> {
            if (!item.equals("motor_part")) Economy.grant(p, Reward.item(item, n));
        }));
        for (String part : balance.parts.keySet()) {
            assertEquals(0, island.winchTier);
            assertTrue(economy.installPart(p, island, part).ok());
        }
        assertEquals(1, island.winchTier);
        assertEquals(Economy.Status.NO_ITEMS, economy.upgradeWinch(p, island, 1).status());
        Economy.grant(p, Reward.item("industrial_motor", 1));
        assertTrue(economy.upgradeWinch(p, island, 1).ok());
        assertEquals(2, island.winchTier);
        assertEquals(0, p.count("industrial_motor"));
        assertTrue(economy.ratePerHour(island) > balance.tiers.getFirst().crownsPerHour());
        assertEquals(Economy.Status.MAX_LEVEL, economy.upgradeWinch(p, island, 2).status());
    }

    @Test
    void twoMembersInstallingTheSamePartOrCollectingAtOncePayOnce() throws Exception {
        PlayerData a = rich();
        PlayerData b = rich();
        IslandData island = island(a, b);
        for (PlayerData p : List.of(a, b)) Economy.grant(p, new Reward(0, 0, balance.parts.get("frame").items()));
        assertEquals(1, race(List.of(() -> economy.installPart(a, island, "frame"), () -> economy.installPart(b, island, "frame"))).stream().filter(Economy.Result::ok).count());
        assertEquals(20_000_000 - balance.parts.get("frame").crowns(), a.crowns + b.crowns);

        island.treasuryMicros = 1_234_567_890L;
        long before = a.crowns + b.crowns;
        List<Economy.Result> collected = race(List.of(() -> economy.collect(a, island), () -> economy.collect(b, island)));
        assertEquals(1, collected.stream().filter(Economy.Result::ok).count());
        assertEquals(before + 1234, a.crowns + b.crowns);
        assertEquals(567_890, island.treasuryMicros, "the fraction stays in the treasury");
        assertEquals(Economy.Status.NOT_MEMBER, economy.collect(rich(), island).status());
    }

    @Test
    void productionNeedsPresenceAndIgnoresHeadCount() {
        IslandData island = island(rich(), rich(), rich());
        assertFalse(economy.produce(island, 1000, true), "no winch yet");
        island.winchTier = 1;
        for (int s = 0; s < 3600; s++) economy.produce(island, 1000, true);
        assertEquals(balance.tiers.getFirst().crownsPerHour(), island.treasuryCrowns(), 1);
        long stopped = island.treasuryMicros;
        assertFalse(economy.produce(island, 3_600_000, false));
        assertEquals(stopped, island.treasuryMicros);
    }

    @Test
    void replacementRodInvalidatesTheOldTokenAndKeepsProgress() {
        PlayerData p = rich();
        economy.buyEnchant(p, EnchantId.COIN_MAGNET, 0);
        UUID first = Economy.issueRod(p);
        UUID second = Economy.issueRod(p);
        assertNotEquals(first, second);
        assertEquals(second, p.rodToken);
        assertEquals(1, p.level(EnchantId.COIN_MAGNET));
    }

    @Test
    void brokenBalanceIsRejectedWithTheExactPath() {
        var yaml = TestFiles.yaml("balance.yml");
        yaml.set("enchants.keysmith.reward", List.of(1, 2));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> new Balance(yaml)).getMessage().contains("enchants.keysmith.reward"));
    }
}
