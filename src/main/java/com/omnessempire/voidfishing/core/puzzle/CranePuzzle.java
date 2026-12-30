package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

/** Move the hook over one of three bins while the wind pushes it, then drop. The middle of a bin pays in full. */
public final class CranePuzzle extends Puzzle {
    public enum Bin { CROWNS, MATERIALS, SHARDS }

    static final int ROW_HOOK = 9;
    static final int ROW_BINS = 27;
    static final int MOVE_LEFT = 47, DROP = 49, MOVE_RIGHT = 51;
    final List<Bin> bins = new ArrayList<>(List.of(Bin.values()));
    int hook;
    private final long driftMs;
    private final Map<Bin, Reward> full;
    private final Map<Bin, Reward> edge;
    private final RandomGenerator random;
    private long nextDrift = Long.MAX_VALUE;
    private Bin chosen;

    public CranePuzzle(int level, long limitMs, long driftMs, Map<Bin, Reward> full, Map<Bin, Reward> edge, RandomGenerator random) {
        super(EnchantId.CARGO_WINCH, level, limitMs);
        this.driftMs = Math.max(200, driftMs);
        this.full = full;
        this.edge = edge;
        this.random = random;
        Collections.shuffle(bins, new Random(random.nextLong()));
        hook = random.nextInt(9);
    }

    @Override
    public void start(long now) {
        // The menu calls this every tick; only the first call may set the wind, or it would never blow.
        if (startedAt < 0) nextDrift = now + driftMs;
        super.start(now);
    }

    @Override
    protected void onTick(long now) {
        while (now >= nextDrift) {
            nextDrift += driftMs;
            hook = Math.clamp(hook + (random.nextBoolean() ? 1 : -1), 0, 8);
        }
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        switch (slot) {
            case MOVE_LEFT -> hook = Math.max(0, hook - 1);
            case MOVE_RIGHT -> hook = Math.min(8, hook + 1);
            case DROP -> {
                chosen = bins.get(hook / 3);
                finish((hook % 3 == 1 ? full : edge).get(chosen));
            }
            default -> { }
        }
    }

    @Override
    public int progress() {
        return chosen == null ? 0 : 1;
    }

    @Override
    public int goal() {
        return 1;
    }

    private static long amount(Reward reward) {
        return reward.crowns() + reward.shards() + reward.items().values().stream().mapToInt(Integer::intValue).sum();
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        for (int x = 0; x < 9; x++) {
            boolean here = x == hook;
            cells[ROW_HOOK + x] = here ? Cell.of("TRIPWIRE_HOOK", "cargo_winch.hook").glowing() : Cell.of("LIGHT_BLUE_STAINED_GLASS_PANE", "cargo_winch.rail");
            cells[ROW_HOOK + 9 + x] = here ? Cell.of("IRON_CHAIN", "cargo_winch.hook") : Cell.FILLER;
            Bin bin = bins.get(x / 3);
            boolean middle = x % 3 == 1;
            String icon = switch (bin) {
                case CROWNS -> middle ? "GOLD_BLOCK" : "GOLD_NUGGET";
                case MATERIALS -> middle ? "BARREL" : "COPPER_INGOT";
                case SHARDS -> middle ? "AMETHYST_BLOCK" : "AMETHYST_SHARD";
            };
            long amount = amount((middle ? full : edge).get(bin));
            cells[ROW_BINS + x] = Cell.of(icon, 1, "cargo_winch.bin-" + bin.name().toLowerCase(java.util.Locale.ROOT), Map.of("value", amount));
        }
        cells[MOVE_LEFT] = Cell.of("ARROW", "cargo_winch.left");
        cells[DROP] = Cell.of("ANVIL", "cargo_winch.drop");
        cells[MOVE_RIGHT] = Cell.of("ARROW", "cargo_winch.right");
    }
}
