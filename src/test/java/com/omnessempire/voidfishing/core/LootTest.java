package com.omnessempire.voidfishing.core;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.TestFiles;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LootTest {
    private final Balance balance = TestFiles.balance();
    private final Loot loot = new Loot(balance, new Random(7));

    private static PlayerData player() {
        return new PlayerData(UUID.randomUUID(), "Test");
    }

    @Test
    void weightsFollowTheConfigAndLockedSpecialsNeverAppear() {
        PlayerData fresh = player();
        int money = 0;
        for (int i = 0; i < 100_000; i++) {
            Loot.Outcome o = loot.roll(fresh);
            assertNull(o.special());
            if (o.item() == null) money++;
        }
        assertEquals(60.0 / 95, money / 100_000.0, 0.01);

        PlayerData p = player();
        p.enchants.put("keysmith", 1);
        int special = 0;
        for (int i = 0; i < 100_000; i++) {
            Loot.Outcome o = loot.roll(p);
            if (o.special() != null) {
                assertEquals(EnchantId.KEYSMITH, o.special());
                special++;
            }
        }
        assertEquals(0.05, special / 100_000.0, 0.005);
    }

    @Test
    void aCatchPaysExactlyOnce() {
        PlayerData p = player();
        Loot.Catch hooked = new Loot.Catch(Loot.Outcome.ofMoney(10));
        assertNotNull(loot.resolve(p, hooked, false));
        assertNull(loot.resolve(p, hooked, true));
        assertEquals(10, p.crowns);
        assertEquals(1, p.stat("catches"));
    }

    @Test
    void coinMagnetAddsItsShareAndIsAlwaysVisible() {
        for (int level = 1; level <= 5; level++) {
            PlayerData p = player();
            p.enchants.put("coin_magnet", level);
            long bonus = 0;
            for (int i = 0; i < 20_000; i++) {
                Loot.Result r = loot.resolve(p, new Loot.Catch(Loot.Outcome.ofMoney(100)), false);
                assertTrue(r.bonus() >= 1);
                assertEquals(100, r.base());
                bonus += r.bonus();
            }
            assertEquals(balance.enchant(EnchantId.COIN_MAGNET).value("bonus", level), bonus / 2_000_000.0, 0.002);
        }
    }

    @Test
    void doubleHookAddsOneOrdinaryCatchAtItsChance() {
        PlayerData p = player();
        for (EnchantId id : EnchantId.values()) p.enchants.put(id.id, 1);
        int doubles = 0;
        for (int i = 0; i < 50_000; i++) {
            Loot.Result r = loot.resolve(p, new Loot.Catch(Loot.Outcome.ofItem("void_rope", 1)), false);
            if (r.second() != null) {
                doubles++;
                assertNull(r.second().special());
            }
        }
        assertEquals(0.06, doubles / 50_000.0, 0.005);
        assertNull(loot.resolve(p, new Loot.Catch(Loot.Outcome.ofSpecial(EnchantId.KEYSMITH)), true).second());
    }

    @Test
    void appraiserGamblesOnceAndEitherLosesOrImproves() {
        PlayerData p = player();
        p.enchants.put("appraiser", 1);
        int lost = 0;
        for (int i = 0; i < 20_000; i++) {
            Loot.Catch hooked = new Loot.Catch(Loot.Outcome.ofMoney(10));
            assertTrue(hooked.canGoDeeper());
            if (loot.goDeeper(p, hooked)) {
                assertEquals(18, hooked.outcome.money());
                assertFalse(hooked.canGoDeeper());
            } else {
                lost++;
                assertNull(loot.resolve(p, hooked, true), "a lost catch pays nothing");
            }
            assertThrows(IllegalStateException.class, () -> loot.goDeeper(p, hooked));
        }
        assertEquals(0.42, lost / 20_000.0, 0.015);
        assertFalse(new Loot.Catch(Loot.Outcome.ofSpecial(EnchantId.KEYSMITH)).canGoDeeper());
        p.enchants.put("appraiser", 3);
        assertArrayEquals(new long[] {10, 10}, loot.estimate(p, Loot.Outcome.ofMoney(10)));
    }

    @Test
    void fifthPreciseReelPaysThePouchAndAMissResets() {
        PlayerData p = player();
        p.enchants.put("combo_reel", 2);
        for (int i = 1; i <= 4; i++) {
            Loot.Result r = loot.resolve(p, new Loot.Catch(Loot.Outcome.ofItem("void_rope", 1)), true);
            assertEquals(i, r.combo());
            assertEquals(0, r.pouch());
        }
        assertEquals(90, loot.resolve(p, new Loot.Catch(Loot.Outcome.ofItem("void_rope", 1)), true).pouch());
        assertEquals(0, p.combo);
        loot.resolve(p, new Loot.Catch(Loot.Outcome.ofItem("void_rope", 1)), true);
        loot.resolve(p, new Loot.Catch(Loot.Outcome.ofItem("void_rope", 1)), false);
        assertEquals(0, p.combo);
    }

    @Test
    void preciseZoneGrowsWithComboReel() {
        PlayerData p = player();
        assertFalse(loot.isPrecise(p, balance.preciseStartMs - 1));
        assertTrue(loot.isPrecise(p, balance.preciseStartMs));
        long after = balance.preciseStartMs + balance.preciseLengthMs + 50;
        assertFalse(loot.isPrecise(p, after));
        p.enchants.put("combo_reel", 1);
        assertTrue(loot.isPrecise(p, after));
    }
}
