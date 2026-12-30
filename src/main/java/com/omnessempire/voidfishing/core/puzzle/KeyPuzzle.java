package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

/** Copy the four visible tooth heights using the offered parts. A wrong key can be corrected until time runs out. */
public final class KeyPuzzle extends Puzzle {
    static final int LOCK = 11;
    static final int KEY = 20;
    static final int PARTS = 36;
    static final int TEETH = 4;
    final int[] profile = new int[TEETH];
    final List<Integer> parts = new ArrayList<>();
    /** Index into parts for each key position, or -1. */
    final int[] key = {-1, -1, -1, -1};
    private final Reward success;

    public KeyPuzzle(int level, long limitMs, int decoys, Reward success, RandomGenerator random) {
        super(EnchantId.KEYSMITH, level, limitMs);
        this.success = success;
        for (int i = 0; i < TEETH; i++) parts.add(profile[i] = random.nextInt(1, 6));
        for (int i = 0; i < Math.clamp(decoys, 0, 5); i++) parts.add(random.nextInt(1, 6));
        Collections.shuffle(parts, new Random(random.nextLong()));
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        if (slot >= KEY && slot < KEY + TEETH) {
            key[slot - KEY] = -1;
            return;
        }
        int part = slot - PARTS;
        if (part < 0 || part >= parts.size() || used(part)) return;
        for (int i = 0; i < TEETH; i++) {
            if (key[i] < 0) {
                key[i] = part;
                break;
            }
        }
        if (progress() == TEETH) finish(success);
    }

    private boolean used(int part) {
        for (int k : key) if (k == part) return true;
        return false;
    }

    @Override
    public int progress() {
        int right = 0;
        for (int i = 0; i < TEETH; i++) if (key[i] >= 0 && parts.get(key[i]) == profile[i]) right++;
        return right;
    }

    @Override
    public int goal() {
        return TEETH;
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        cells[LOCK - 1] = Cell.of("CHEST", "keysmith.lock");
        cells[KEY - 1] = Cell.of("TRIAL_KEY", "keysmith.key");
        for (int i = 0; i < TEETH; i++) {
            cells[LOCK + i] = Cell.of("IRON_NUGGET", profile[i], "keysmith.profile", Map.of("number", profile[i]));
            if (key[i] < 0) {
                cells[KEY + i] = Cell.of("LIGHT_GRAY_STAINED_GLASS_PANE", "keysmith.empty");
            } else {
                int height = parts.get(key[i]);
                boolean fits = height == profile[i];
                Cell tooth = Cell.of(fits ? "GOLD_NUGGET" : "REDSTONE", height, fits ? "keysmith.fits" : "keysmith.wrong", Map.of("number", height));
                cells[KEY + i] = fits ? tooth.glowing() : tooth;
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            cells[PARTS + i] = used(i) ? Cell.of("GRAY_STAINED_GLASS_PANE", "keysmith.used")
                    : Cell.of("GOLD_NUGGET", parts.get(i), "keysmith.part", Map.of("number", parts.get(i)));
        }
    }
}
