package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Three dials 1..9. A dial locks open the moment it shows its target; each open dial pays a third. */
public final class SafePuzzle extends Puzzle {
    static final int[] DIALS = {29, 31, 33};
    static final int[] TARGETS = {11, 13, 15};
    static final int[] LOCKS = {20, 22, 24};
    final int[] value = new int[3];
    final int[] target = new int[3];
    private final long crowns;
    private final long shards;

    public SafePuzzle(int level, long limitMs, int maxSteps, long crowns, long shards, RandomGenerator random) {
        super(EnchantId.SAFECRACKER, level, limitMs);
        this.crowns = crowns;
        this.shards = shards;
        for (int i = 0; i < 3; i++) {
            target[i] = random.nextInt(9);
            int steps = random.nextInt(1, Math.clamp(maxSteps, 1, 4) + 1);
            value[i] = Math.floorMod(target[i] + (random.nextBoolean() ? steps : -steps), 9);
        }
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        for (int i = 0; i < 3; i++) {
            if (slot == DIALS[i] && value[i] != target[i]) {
                value[i] = Math.floorMod(value[i] + (right ? -1 : 1), 9);
                if (progress() == 3) finish(partial());
            }
        }
    }

    @Override
    protected Reward partial() {
        int open = progress();
        return new Reward(crowns * open / 3, open == 3 ? shards : 0, Map.of());
    }

    @Override
    public int progress() {
        int open = 0;
        for (int i = 0; i < 3; i++) if (value[i] == target[i]) open++;
        return open;
    }

    @Override
    public int goal() {
        return 3;
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        for (int i = 0; i < 3; i++) {
            boolean open = value[i] == target[i];
            cells[TARGETS[i]] = Cell.of("GOLD_NUGGET", target[i] + 1, "safecracker.target", Map.of("number", target[i] + 1));
            cells[LOCKS[i]] = Cell.of(open ? "LIME_STAINED_GLASS_PANE" : "RED_STAINED_GLASS_PANE", open ? "safecracker.open" : "safecracker.closed");
            Cell dial = Cell.of(open ? "GOLD_INGOT" : "IRON_INGOT", value[i] + 1, open ? "safecracker.dial-open" : "safecracker.dial",
                    Map.of("number", value[i] + 1, "target", target[i] + 1));
            cells[DIALS[i]] = open ? dial.glowing() : dial;
        }
    }
}
