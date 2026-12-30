package com.omnessempire.voidfishing.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A standalone-mode island: ownership, dock, fishing area and winch. */
public final class IslandData {
    public static final int FORMAT = 1;

    /** Inclusive block box. */
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public static Box of(int ax, int ay, int az, int bx, int by, int bz) {
            return new Box(Math.min(ax, bx), Math.min(ay, by), Math.min(az, bz),
                    Math.max(ax, bx), Math.max(ay, by), Math.max(az, bz));
        }

        public boolean contains(double x, double y, double z) {
            return containsColumn(x, z) && y >= minY && y < maxY + 1.0;
        }

        public boolean containsColumn(double x, double z) {
            return x >= minX && x < maxX + 1.0 && z >= minZ && z < maxZ + 1.0;
        }
    }

    public int format = FORMAT;
    public String id;
    public long revision;
    public UUID owner;
    /** Every member including the owner, with the last known name. */
    public Map<UUID, String> members = new LinkedHashMap<>();
    public String world;
    public Box region;
    /** Null until an administrator sets the dock. */
    public double[] dock;
    public float dockYaw;
    public Box fishingArea;
    public boolean publicDock;
    public Set<String> winchParts = new LinkedHashSet<>();
    public int winchTier;
    /** Uncollected production in millionths of a Crown, so per-second payouts are not rounded away. */
    public long treasuryMicros;

    public boolean isMember(UUID player) {
        return members.containsKey(player);
    }

    public long treasuryCrowns() {
        return treasuryMicros / 1_000_000L;
    }
}
