package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Watch a sequence of symbols, then repeat it. The time limit only covers the repeating phase. */
public final class CapsulePuzzle extends Puzzle {
    static final String[] SYMBOLS = {"SUNFLOWER", "FEATHER", "AMETHYST_SHARD", "EMERALD", "BONE", "NAUTILUS_SHELL"};
    static final int SCREEN = 22;
    static final int BUTTONS = 37;
    private static final long LEAD_IN = 1000;
    final int[] sequence;
    private final long showMs;
    private final Reward success;
    private int entered;
    private boolean failed;

    public CapsulePuzzle(int level, int length, long showMs, long answerMs, Reward success, RandomGenerator random) {
        super(EnchantId.TIME_CAPSULE, level, answerMs);
        this.showMs = showMs;
        this.success = success;
        sequence = new int[Math.clamp(length, 1, 7)];
        for (int i = 0; i < sequence.length; i++) {
            // Never the same symbol twice in a row, so a change on screen always means a new step.
            sequence[i] = i == 0 ? random.nextInt(6) : (sequence[i - 1] + random.nextInt(1, 6)) % 6;
        }
    }

    private long showEnds() {
        return startedAt + LEAD_IN + showMs * sequence.length;
    }

    /** Position currently on screen, or -1 before the first symbol and while answering. */
    int showing(long now) {
        long since = now - startedAt - LEAD_IN;
        return startedAt < 0 || since < 0 || now >= showEnds() ? -1 : (int) (since / showMs);
    }

    @Override
    public long remainingMs(long now) {
        return startedAt < 0 || now < showEnds() ? limitMs : Math.max(0, limitMs - (now - showEnds()));
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        int symbol = (slot - BUTTONS);
        if (now < showEnds() || symbol < 0 || symbol >= 6) return;
        if (symbol != sequence[entered]) {
            failed = true;
            finish(Reward.NONE);
        } else if (++entered == sequence.length) {
            finish(success);
        }
    }

    @Override
    public int progress() {
        return entered;
    }

    @Override
    public int goal() {
        return sequence.length;
    }

    @Override
    public boolean isSuccess() {
        return !failed && super.isSuccess();
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        boolean watching = startedAt < 0 || now < showEnds();
        int step = showing(now);
        if (step >= 0) {
            cells[SCREEN] = Cell.of(SYMBOLS[sequence[step]], step + 1, "time_capsule.show", Map.of("done", step + 1, "total", goal())).glowing();
        } else {
            cells[SCREEN] = Cell.of(watching ? "ENDER_EYE" : "LIME_DYE", watching ? "time_capsule.watch" : "time_capsule.repeat");
        }
        for (int i = 0; i < sequence.length; i++) {
            cells[10 + i] = i < entered ? Cell.of(SYMBOLS[sequence[i]], i + 1, "time_capsule.entered", Map.of("number", i + 1))
                    : Cell.of("LIGHT_GRAY_STAINED_GLASS_PANE", i + 1, "time_capsule.pending", Map.of("number", i + 1));
        }
        for (int i = 0; i < 6; i++) {
            cells[BUTTONS + i] = watching ? Cell.of("GRAY_STAINED_GLASS_PANE", "time_capsule.wait") : Cell.of(SYMBOLS[i], "time_capsule.button");
        }
    }
}
