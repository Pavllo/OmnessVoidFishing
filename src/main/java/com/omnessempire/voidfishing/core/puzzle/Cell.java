package com.omnessempire.voidfishing.core.puzzle;

import java.util.Map;

/**
 * One rendered slot, free of Bukkit types.
 *
 * @param icon   vanilla material name, or "TILE" for a pipe piece drawn with {@code mask} and {@code lit}
 * @param key    language key below "puzzle."; "" for a nameless filler
 * @param args   placeholder values; numbers are styled by the theme
 * @param lore   whether the key also has a "-lore" list
 */
public record Cell(String icon, int amount, String key, Map<String, Object> args, boolean glow, int mask, boolean lit, boolean lore) {
    public static final Cell FILLER = new Cell("BLACK_STAINED_GLASS_PANE", 1, "", Map.of(), false, 0, false, false);

    public static Cell of(String icon, int amount, String key, Map<String, Object> args) {
        return new Cell(icon, Math.clamp(amount, 1, 64), key, args, false, 0, false, false);
    }

    public static Cell of(String icon, String key) {
        return of(icon, 1, key, Map.of());
    }

    public static Cell tile(int mask, boolean lit, String key, Map<String, Object> args) {
        return new Cell("TILE", 1, key, args, false, mask, lit, false);
    }

    public Cell glowing() {
        return new Cell(icon, amount, key, args, true, mask, lit, lore);
    }

    public Cell withLore() {
        return new Cell(icon, amount, key, args, glow, mask, lit, true);
    }
}
