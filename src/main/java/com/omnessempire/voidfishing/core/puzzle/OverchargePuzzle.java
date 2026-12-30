package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * The cell gains value every pulse and bursts on a pulse drawn uniformly from (safe, max]. The risk shown is
 * the true chance that the next pulse bursts it. Closing the window cashes out, exactly like the button.
 */
public final class OverchargePuzzle extends Puzzle {
    static final int CELL = 22;
    static final int CASH = 40;
    static final int BAR = 27;
    final int burstAt;
    private final int safe;
    private final int max;
    private final double base;
    private final double growth;
    private final long shards;
    private final long[] pulseAt;
    private int pulse;
    private boolean burst;
    private long now;

    public OverchargePuzzle(int level, double base, double growth, int safe, int max, long pulseMs, double speedup,
                            long shards, RandomGenerator random) {
        this(level, base, growth, safe, Math.max(max, safe + 1), schedule(pulseMs, speedup, Math.max(max, safe + 1)), shards, random);
    }

    private OverchargePuzzle(int level, double base, double growth, int safe, int max, long[] schedule, long shards, RandomGenerator random) {
        super(EnchantId.OVERCHARGE, level, schedule[max] + 1000);
        this.base = base;
        this.growth = growth;
        this.safe = safe;
        this.max = max;
        this.pulseAt = schedule;
        this.shards = shards;
        this.burstAt = random.nextInt(safe + 1, max + 1);
    }

    /** schedule[p] is the time of pulse p; pulses come faster as the cell fills. */
    private static long[] schedule(long first, double speedup, int max) {
        long[] at = new long[max + 1];
        double gap = first;
        for (int p = 1; p <= max; p++) {
            at[p] = at[p - 1] + Math.max(250, Math.round(gap));
            gap *= speedup;
        }
        return at;
    }

    @Override
    protected void onTick(long now) {
        this.now = now;
        while (!burst && pulse < max && now - startedAt >= pulseAt[pulse + 1]) {
            pulse++;
            if (pulse >= burstAt) {
                burst = true;
                finish(Reward.NONE);
            }
        }
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        if (slot == CASH) finish(partial());
    }

    @Override
    protected Reward partial() {
        return burst ? Reward.NONE : new Reward(value(), pulse > safe ? shards : 0, Map.of());
    }

    public long value() {
        return Math.round(base * Math.pow(growth, pulse));
    }

    /** Chance from 0 to 1 that the next pulse bursts the cell. */
    public double risk() {
        return pulse < safe ? 0 : 1.0 / (max - pulse);
    }

    public int pulses() {
        return pulse;
    }

    @Override
    public int progress() {
        return pulse;
    }

    @Override
    public int goal() {
        return max;
    }

    @Override
    public boolean isSuccess() {
        return isDone() && !burst;
    }

    @Override
    public long remainingMs(long now) {
        if (startedAt < 0 || pulse >= max) return pulseAt[1];
        return Math.max(1, startedAt + pulseAt[pulse + 1] - now);
    }

    private String state() {
        return risk() == 0 ? "stable" : risk() < 0.34 ? "unstable" : "critical";
    }

    @Override
    public Map<String, Object> status(long now) {
        return Map.of("value", value(), "risk", risk(), "done", pulse, "total", max, "seconds", seconds(now));
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        String icon = switch (state()) {
            case "stable" -> "LIME_CONCRETE";
            case "unstable" -> "YELLOW_CONCRETE";
            default -> "RED_CONCRETE";
        };
        cells[CELL] = Cell.of(icon, pulse + 1, "overcharge." + state(), Map.of("value", value(), "risk", risk())).withLore();
        for (int i = 0; i < 9; i++) {
            boolean filled = i < Math.round(9.0 * pulse / max);
            cells[BAR + i] = Cell.of(filled ? icon.replace("CONCRETE", "STAINED_GLASS_PANE") : "GRAY_STAINED_GLASS_PANE", 1,
                    "overcharge.bar-fill", Map.of("done", pulse, "total", max));
        }
        cells[CASH] = Cell.of("GOLD_BLOCK", 1, "overcharge.cash", Map.of("value", value())).withLore();
    }
}
