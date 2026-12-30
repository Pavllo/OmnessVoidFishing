package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Rotate pieces until the source on the left feeds every sink on the right. Boards are generated from a
 * finished connection and then scrambled, so a solution always exists. Used by Circuit Hook and Treasure Map.
 */
public final class PipePuzzle extends Puzzle {
    static final int UP = 1, RIGHT = 2, DOWN = 4, LEFT = 8;
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};

    final int size;
    final int[] mask;
    final int sourceRow;
    final int[] sinkRows;
    /** Index of the blocked tile, or -1. */
    final int blocked;
    private final Reward success;
    private final boolean industrial;

    private PipePuzzle(EnchantId type, int level, long limitMs, int size, int[] mask, int sourceRow, int[] sinkRows,
                       int blocked, boolean industrial, Reward success) {
        super(type, level, limitMs);
        this.size = size;
        this.mask = mask;
        this.sourceRow = sourceRow;
        this.sinkRows = sinkRows;
        this.blocked = blocked;
        this.industrial = industrial;
        this.success = success;
    }

    /** @param variant 1 = one motor, 2 = a branch to two motors, 3 = a branch around a blocked tile */
    public static PipePuzzle circuit(int level, long limitMs, int variant, boolean industrial, Reward success, RandomGenerator random) {
        while (true) {
            int source = random.nextInt(3);
            int[] sinks = variant >= 2 ? new int[] {0, 2} : new int[] {random.nextInt(3)};
            int blocked = variant >= 3 ? (random.nextBoolean() ? 4 : 1 + 6 * random.nextInt(2)) : -1;
            int[] mask = connect(3, source, sinks, blocked, false, random);
            if (mask == null) continue;
            PipePuzzle puzzle = new PipePuzzle(EnchantId.CIRCUIT_HOOK, level, limitMs, 3, mask, source, sinks, blocked, industrial, success);
            if (puzzle.scramble(random)) return puzzle;
        }
    }

    /** Two by two; the route always runs through all four pieces. */
    public static PipePuzzle map(int level, long limitMs, Reward success, RandomGenerator random) {
        while (true) {
            int row = random.nextInt(2);
            int[] mask = connect(2, row, new int[] {row}, -1, true, random);
            PipePuzzle puzzle = new PipePuzzle(EnchantId.TREASURE_MAP, level, limitMs, 2, mask, row, new int[] {row}, -1, false, success);
            if (puzzle.scramble(random)) return puzzle;
        }
    }

    private static int[] connect(int n, int source, int[] sinks, int blocked, boolean useAll, RandomGenerator random) {
        int[] mask = new int[n * n];
        boolean[] inTree = new boolean[n * n];
        int start = source * n;
        if (start == blocked) return null;
        for (int s = 0; s < sinks.length; s++) {
            int end = sinks[s] * n + n - 1;
            if (end == blocked) return null;
            if (!inTree[end]) {
                List<Integer> path = new ArrayList<>();
                boolean[] seen = new boolean[n * n];
                if (!walk(n, end, start, inTree, s == 0, blocked, useAll, seen, path, random)) return null;
                for (int i = 0; i < path.size(); i++) {
                    inTree[path.get(i)] = true;
                    if (i > 0) join(n, mask, path.get(i - 1), path.get(i));
                }
            }
            mask[end] |= RIGHT;
        }
        mask[start] |= LEFT;
        int[] shapes = {UP | DOWN, UP | RIGHT, UP | RIGHT | DOWN};
        for (int i = 0; i < mask.length; i++) {
            if (mask[i] == 0 && i != blocked) mask[i] = shapes[random.nextInt(sinks.length > 1 ? 3 : 2)];
        }
        return mask;
    }

    /** Random depth-first walk from a sink to the source, or to the existing tree for later sinks. */
    private static boolean walk(int n, int at, int start, boolean[] tree, boolean first, int blocked, boolean useAll,
                                boolean[] seen, List<Integer> path, RandomGenerator random) {
        seen[at] = true;
        path.add(at);
        if ((first ? at == start : tree[at]) && (!useAll || path.size() == n * n)) return true;
        int offset = random.nextInt(4);
        for (int k = 0; k < 4; k++) {
            int d = (k + offset) % 4;
            int x = at % n + DX[d];
            int y = at / n + DY[d];
            int next = y * n + x;
            if (x < 0 || y < 0 || x >= n || y >= n || next == blocked || seen[next]) continue;
            if (walk(n, next, start, tree, first, blocked, useAll, seen, path, random)) return true;
        }
        path.removeLast();
        seen[at] = false;
        return false;
    }

    private static void join(int n, int[] mask, int a, int b) {
        for (int d = 0; d < 4; d++) {
            if (a % n + DX[d] == b % n && a / n + DY[d] == b / n) {
                mask[a] |= 1 << d;
                mask[b] |= 1 << ((d + 2) % 4);
            }
        }
    }

    private boolean scramble(RandomGenerator random) {
        for (int i = 0; i < mask.length; i++) {
            for (int turns = random.nextInt(4); turns > 0; turns--) mask[i] = rotate(mask[i]);
        }
        return progress() < goal();
    }

    static int rotate(int mask) {
        return ((mask << 1) | (mask >> 3)) & 15;
    }

    boolean[] powered() {
        boolean[] on = new boolean[mask.length];
        int start = sourceRow * size;
        if ((mask[start] & LEFT) == 0) return on;
        ArrayDeque<Integer> open = new ArrayDeque<>(List.of(start));
        on[start] = true;
        while (!open.isEmpty()) {
            int at = open.poll();
            for (int d = 0; d < 4; d++) {
                int x = at % size + DX[d];
                int y = at / size + DY[d];
                if ((mask[at] & 1 << d) == 0 || x < 0 || y < 0 || x >= size || y >= size) continue;
                int next = y * size + x;
                if (!on[next] && (mask[next] & 1 << ((d + 2) % 4)) != 0) {
                    on[next] = true;
                    open.add(next);
                }
            }
        }
        return on;
    }

    private boolean fed(boolean[] on, int sinkRow) {
        int at = sinkRow * size + size - 1;
        return on[at] && (mask[at] & RIGHT) != 0;
    }

    /** Inventory slot of a tile. */
    public int slot(int tile) {
        return (tile / size + (size == 3 ? 1 : 2)) * 9 + tile % size + 3;
    }

    @Override
    protected void onClick(int slot, boolean right, long now) {
        for (int i = 0; i < mask.length; i++) {
            if (slot != slot(i) || i == blocked) continue;
            for (int turns = right ? 3 : 1; turns > 0; turns--) mask[i] = rotate(mask[i]);
            if (progress() == goal()) finish(success);
        }
    }

    @Override
    public int progress() {
        boolean[] on = powered();
        return (int) Arrays.stream(sinkRows).filter(row -> fed(on, row)).count();
    }

    @Override
    public int goal() {
        return sinkRows.length;
    }

    @Override
    protected void draw(Cell[] cells, long now) {
        boolean circuit = type == EnchantId.CIRCUIT_HOOK;
        boolean[] on = powered();
        cells[slot(sourceRow * size) - 1] = Cell.of(circuit ? "REDSTONE_BLOCK" : "OAK_BOAT", type.id + ".source").glowing();
        for (int row : sinkRows) {
            boolean fed = fed(on, row);
            Cell sink = Cell.of(circuit ? (industrial ? "BLAST_FURNACE" : "PISTON") : "RED_BANNER",
                    type.id + (fed ? ".sink-on" : ".sink-off"));
            cells[slot(row * size + size - 1) + 1] = fed ? sink.glowing() : sink;
        }
        for (int i = 0; i < mask.length; i++) {
            cells[slot(i)] = i == blocked ? Cell.of("BARRIER", type.id + ".blocked")
                    : Cell.tile(mask[i], on[i], on[i] ? type.id + ".tile-on" : type.id + ".tile-off", Map.of("arrows", arrows(mask[i])));
        }
    }

    static String arrows(int mask) {
        StringBuilder text = new StringBuilder();
        String[] symbols = {"↑", "→", "↓", "←"};
        for (int d = 0; d < 4; d++) if ((mask & 1 << d) != 0) text.append(text.isEmpty() ? "" : " ").append(symbols[d]);
        return text.toString();
    }
}
