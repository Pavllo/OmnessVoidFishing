package com.omnessempire.voidfishing.core.puzzle;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.TestFiles;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Every board is played only through clicks on slots a player can see. */
class PuzzleTest {
    private static final long T0 = 5_000_000;
    private final Balance balance = TestFiles.balance();

    private Puzzle create(EnchantId type, int level, long seed) {
        return Puzzles.create(balance, type, level, new Random(seed));
    }

    private static Puzzle started(Puzzle p) {
        p.start(T0);
        return p;
    }

    /** Solves the board; returns the time of the last click. */
    private static long solve(Puzzle puzzle) {
        long now = T0;
        switch (puzzle) {
            case SafePuzzle p -> {
                for (int i = 0; i < 3; i++) while (p.value[i] != p.target[i]) p.click(SafePuzzle.DIALS[i], false, now);
            }
            case PipePuzzle p -> assertTrue(solvePipes(p, 0, now), "unsolvable board");
            case KeyPuzzle p -> {
                boolean[] used = new boolean[p.parts.size()];
                for (int tooth : p.profile) {
                    for (int i = 0; i < used.length; i++) {
                        if (!used[i] && p.parts.get(i) == tooth) {
                            used[i] = true;
                            p.click(KeyPuzzle.PARTS + i, false, now);
                            break;
                        }
                    }
                }
            }
            case RelicPuzzle p -> {
                for (int i = 0; i < 4; i++) while (p.turn[i] != p.target[i]) p.click(RelicPuzzle.PIECES[i], false, now);
            }
            case OverchargePuzzle p -> p.click(OverchargePuzzle.CASH, false, now);
            case CapsulePuzzle p -> {
                while (p.render(now)[CapsulePuzzle.BUTTONS].icon().equals("GRAY_STAINED_GLASS_PANE")) now += 50;
                for (int symbol : p.sequence) p.click(CapsulePuzzle.BUTTONS + symbol, false, now);
            }
            case CranePuzzle p -> p.click(CranePuzzle.DROP, false, now);
            default -> fail("unknown puzzle");
        }
        return now;
    }

    /** Exhaustive search over rotations, clicking only. */
    private static boolean solvePipes(PipePuzzle p, int tile, long now) {
        if (p.isDone()) return true;
        if (tile == p.mask.length) return false;
        for (int turn = 0; turn < 4; turn++) {
            if (solvePipes(p, tile + 1, now)) return true;
            p.click(p.slot(tile), false, now);
            if (p.isDone()) return true;
        }
        return false;
    }

    @Test
    void everyChallengeAtEveryLevelStartsUnsolvedAndIsSolvable() {
        for (EnchantId type : EnchantId.specials()) {
            for (int level = 1; level <= balance.enchant(type).maxLevel; level++) {
                // The exhaustive pipe search is the slow one: 4^9 boards at worst.
                int boards = type == EnchantId.CIRCUIT_HOOK ? 60 : 300;
                for (int seed = 0; seed < boards; seed++) {
                    Puzzle p = started(create(type, level, seed));
                    assertFalse(p.isDone());
                    if (type != EnchantId.OVERCHARGE && type != EnchantId.CARGO_WINCH) assertTrue(p.progress() < p.goal());
                    long end = solve(p);
                    assertTrue(p.isDone() && p.isSuccess(), type + " " + level + " " + seed);
                    assertTrue(p.remainingMs(end) > 0);
                    Reward reward = p.takeReward();
                    if (type == EnchantId.TREASURE_MAP) assertTrue(reward.isEmpty(), "the treasure pays, not the map");
                    else assertFalse(reward.isEmpty(), type.id);
                    assertNull(p.takeReward(), "second payout");
                    p.click(CranePuzzle.DROP, false, end);
                    p.abandon();
                    assertNull(p.takeReward());
                }
            }
        }
    }

    @Test
    void theClockStartsWhenTheBoardIsShown() {
        Puzzle p = create(EnchantId.SAFECRACKER, 1, 1);
        p.tick(T0 + 1_000_000);
        p.click(SafePuzzle.DIALS[0], false, T0);
        assertFalse(p.isDone());
        assertEquals(10_000, p.remainingMs(T0 + 1_000_000));
        p.start(T0);
        p.start(T0 + 9_000);
        p.tick(T0 + 9_999);
        assertFalse(p.isDone());
        p.tick(T0 + 10_000);
        assertTrue(p.isDone());
    }

    @Test
    void timeoutAndClosingPayOnlyWhatWasEarned() {
        for (EnchantId type : EnchantId.specials()) {
            if (type == EnchantId.OVERCHARGE) continue;
            for (boolean close : new boolean[] {true, false}) {
                Puzzle p = started(create(type, 1, 3));
                if (close) p.abandon();
                else p.tick(T0 + 10_000_000);
                assertTrue(p.isDone());
                assertFalse(p.isSuccess());
                assertTrue(p.takeReward().isEmpty(), type.id);
            }
        }
        SafePuzzle safe = (SafePuzzle) started(create(EnchantId.SAFECRACKER, 1, 5));
        while (safe.value[1] != safe.target[1]) safe.click(SafePuzzle.DIALS[1], true, T0);
        safe.abandon();
        assertEquals(new Reward(balance.enchant(EnchantId.SAFECRACKER).intValue("reward", 1) / 3, 0, java.util.Map.of()), safe.takeReward());
    }

    @Test
    void lateClicksDoNotCount() {
        SafePuzzle p = (SafePuzzle) started(create(EnchantId.SAFECRACKER, 1, 9));
        int before = p.value[0];
        p.click(SafePuzzle.DIALS[0], false, T0 + 10_001);
        assertEquals(before, p.value[0]);
        assertTrue(p.isDone());
    }

    @Test
    void overchargeRiskIsTheRealChance() {
        Balance.Enchant e = balance.enchant(EnchantId.OVERCHARGE);
        int safe = e.intValue("safe-pulses", 1);
        int bursts = 0;
        int reached = 0;
        double shown = 0;
        for (int seed = 0; seed < 20_000; seed++) {
            OverchargePuzzle p = (OverchargePuzzle) started(create(EnchantId.OVERCHARGE, 1, seed));
            long now = T0;
            while (p.pulses() < safe) {
                assertEquals(0, p.pulses() < safe ? p.risk() : 0);
                p.tick(now += 10);
            }
            assertFalse(p.isDone(), "burst on a safe pulse");
            reached++;
            shown = p.risk();
            while (p.pulses() == safe) p.tick(now += 10);
            if (p.isDone()) {
                bursts++;
                assertFalse(p.isSuccess());
                assertTrue(p.takeReward().isEmpty());
            }
        }
        assertEquals(shown, bursts / (double) reached, 0.015);
    }

    @Test
    void overchargeAlwaysBurstsInTheEndAndClosingCashesOut() {
        for (int seed = 0; seed < 200; seed++) {
            Puzzle p = started(create(EnchantId.OVERCHARGE, 3, seed));
            p.tick(T0 + 1_000_000);
            assertTrue(p.isDone() && p.takeReward().isEmpty());
        }
        OverchargePuzzle p = (OverchargePuzzle) started(create(EnchantId.OVERCHARGE, 1, 1));
        p.tick(T0 + 1600);
        long value = p.value();
        p.abandon();
        assertEquals(value, p.takeReward().crowns());
    }

    @Test
    void capsuleFailsOnTheFirstWrongSymbolAndIgnoresClicksWhileShowing() {
        CapsulePuzzle p = (CapsulePuzzle) started(create(EnchantId.TIME_CAPSULE, 1, 4));
        p.click(CapsulePuzzle.BUTTONS + p.sequence[0], false, T0 + 10);
        assertEquals(0, p.progress());
        long now = T0 + 1000 + 900L * p.sequence.length;
        p.click(CapsulePuzzle.BUTTONS + (p.sequence[0] + 1) % 6, false, now);
        assertTrue(p.isDone() && !p.isSuccess());
        for (int i = 1; i < p.sequence.length; i++) assertNotEquals(p.sequence[i - 1], p.sequence[i]);
    }

    @Test
    void circuitVariantsAddABranchAndABlockedTile() {
        for (int seed = 0; seed < 100; seed++) {
            PipePuzzle one = (PipePuzzle) create(EnchantId.CIRCUIT_HOOK, 1, seed);
            PipePuzzle two = (PipePuzzle) create(EnchantId.CIRCUIT_HOOK, 2, seed);
            PipePuzzle three = (PipePuzzle) create(EnchantId.CIRCUIT_HOOK, 3, seed);
            assertEquals(1, one.goal());
            assertEquals(2, two.goal());
            assertEquals(-1, two.blocked);
            assertTrue(three.goal() == 2 && three.blocked >= 0);
            int before = three.mask[three.blocked];
            three.start(T0);
            three.click(three.slot(three.blocked), false, T0);
            assertEquals(before, three.mask[three.blocked]);
        }
    }

    @Test
    void cranePaysTheBinUnderTheHookAndTheMiddlePaysMore() {
        for (int seed = 0; seed < 300; seed++) {
            CranePuzzle p = (CranePuzzle) started(create(EnchantId.CARGO_WINCH, 1, seed));
            int bin = p.bins.indexOf(CranePuzzle.Bin.CROWNS);
            boolean middle = seed % 2 == 0;
            int goal = bin * 3 + (middle ? 1 : 0);
            while (p.hook < goal) p.click(CranePuzzle.MOVE_RIGHT, false, T0);
            while (p.hook > goal) p.click(CranePuzzle.MOVE_LEFT, false, T0);
            p.click(CranePuzzle.DROP, false, T0);
            assertEquals(middle ? 150 : 75, p.takeReward().crowns());
        }
    }

    @Test
    void windMovesTheCraneEvenThoughTheMenuStartsItOnEveryTick() {
        CranePuzzle p = (CranePuzzle) create(EnchantId.CARGO_WINCH, 1, 1);
        int first = p.hook;
        boolean moved = false;
        for (long now = T0; now < T0 + 10_000; now += 100) {
            p.start(now);
            p.tick(now);
            moved |= p.hook != first;
        }
        assertTrue(moved);
    }

    @Test
    void everyBoardOnlyUsesRealItemsAndSaneAmounts() {
        for (EnchantId type : EnchantId.specials()) {
            Puzzle p = started(create(type, 3, 2));
            for (Cell cell : p.render(T0 + 100)) {
                assertNotNull(cell);
                if (!cell.icon().equals("TILE")) assertDoesNotThrow(() -> org.bukkit.Material.valueOf(cell.icon()), cell.icon());
                assertTrue(cell.amount() >= 1 && cell.amount() <= 64);
            }
        }
    }
}
