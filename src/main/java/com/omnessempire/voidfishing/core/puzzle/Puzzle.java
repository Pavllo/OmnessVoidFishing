package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.Arrays;
import java.util.Map;

/**
 * A challenge on a 6x9 inventory. All times are caller-supplied monotonic milliseconds, so the clock only
 * starts in {@link #start} once the player sees the board. Closing, timing out and disconnecting all end in
 * {@link #abandon}, which keeps whatever was already earned.
 */
public abstract class Puzzle {
    public static final int SIZE = 54;
    public static final int GOAL_SLOT = 4;
    public static final int CLOCK_SLOT = 8;

    public final EnchantId type;
    public final int level;
    protected final long limitMs;
    protected long startedAt = -1;
    private boolean done;
    private boolean taken;
    private Reward reward = Reward.NONE;

    protected Puzzle(EnchantId type, int level, long limitMs) {
        this.type = type;
        this.level = level;
        this.limitMs = limitMs;
    }

    public void start(long now) {
        if (startedAt < 0) startedAt = now;
    }

    public final void click(int slot, boolean right, long now) {
        if (startedAt < 0 || done) return;
        tick(now);
        if (!done) onClick(slot, right, now);
    }

    public final void tick(long now) {
        if (startedAt < 0 || done) return;
        onTick(now);
        if (!done && remainingMs(now) <= 0) abandon();
    }

    public long remainingMs(long now) {
        return startedAt < 0 ? limitMs : Math.max(0, limitMs - (now - startedAt));
    }

    public final void abandon() {
        if (!done) finish(partial());
    }

    protected final void finish(Reward earned) {
        if (done) return;
        done = true;
        reward = earned;
    }

    public final boolean isDone() {
        return done;
    }

    /** The reward, once. Null while running and on every later call. */
    public final synchronized Reward takeReward() {
        if (!done || taken) return null;
        taken = true;
        return reward;
    }

    public final Cell[] render(long now) {
        Cell[] cells = new Cell[SIZE];
        Arrays.fill(cells, Cell.FILLER);
        cells[GOAL_SLOT] = Cell.of("BOOK", type.id + ".goal").withLore();
        int seconds = seconds(now);
        cells[CLOCK_SLOT] = Cell.of(seconds <= 3 ? "REDSTONE_TORCH" : "CLOCK", seconds, "clock", Map.of("seconds", seconds));
        draw(cells, now);
        return cells;
    }

    protected final int seconds(long now) {
        return (int) Math.ceil(remainingMs(now) / 1000.0);
    }

    /** Arguments for the "puzzle.<type>.bar" action bar text. */
    public Map<String, Object> status(long now) {
        return Map.of("done", progress(), "total", goal(), "seconds", seconds(now));
    }

    public abstract int progress();

    public abstract int goal();

    public boolean isSuccess() {
        return progress() >= goal();
    }

    protected abstract void onClick(int slot, boolean right, long now);

    protected void onTick(long now) {}

    protected abstract void draw(Cell[] cells, long now);

    protected Reward partial() {
        return Reward.NONE;
    }
}
