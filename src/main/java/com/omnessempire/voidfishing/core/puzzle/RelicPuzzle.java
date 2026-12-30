package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Four fragments, each with one marked side, turned to match the pattern shown above them. */
public final class RelicPuzzle extends Puzzle {
    static final int[] PATTERN = {10, 12, 14, 16};
    static final int[] PIECES = {28, 30, 32, 34};
    final int[] target = new int[4];
    final int[] turn = new int[4];
    private final Reward success;

    public RelicPuzzle(int level, long limitMs, Reward success, RandomGenerator random) {
        super(EnchantId.RELIC_FORGE, level, limitMs);
        this.success = success;
        for (int i = 0; i < 4; i++) {
            target[i] = random.nextInt(4);
            turn[i] = (target[i] + random.nextInt(1, 4)) % 4;
        }
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        for (int i = 0; i < 4; i++) {
            if (slot == PIECES[i]) turn[i] = (turn[i] + (right ? 3 : 1)) % 4;
        }
        if (progress() == 4) finish(success);
    }

    @Override
    public int progress() {
        int fits = 0;
        for (int i = 0; i < 4; i++) if (turn[i] == target[i]) fits++;
        return fits;
    }

    @Override
    public int goal() {
        return 4;
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        for (int i = 0; i < 4; i++) {
            boolean fits = turn[i] == target[i];
            cells[PATTERN[i]] = Cell.tile(1 << target[i], false, "relic_forge.pattern", Map.of("arrows", PipePuzzle.arrows(1 << target[i])));
            cells[PATTERN[i] + 9] = Cell.of(fits ? "LIME_STAINED_GLASS_PANE" : "RED_STAINED_GLASS_PANE", fits ? "relic_forge.fits" : "relic_forge.wrong");
            cells[PIECES[i]] = Cell.tile(1 << turn[i], fits, "relic_forge.piece", Map.of("arrows", PipePuzzle.arrows(1 << turn[i])));
        }
    }
}
