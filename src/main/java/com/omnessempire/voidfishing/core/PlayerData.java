package com.omnessempire.voidfishing.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything persisted for one player. Rod progress lives here, never on the item. */
public final class PlayerData {
    public static final int FORMAT = 1;

    public int format = FORMAT;
    public UUID uuid;
    public String name = "";
    public long revision;
    public String lang = "";
    public long crowns;
    public long shards;
    public Map<String, Integer> storage = new LinkedHashMap<>();
    public Map<String, Integer> enchants = new LinkedHashMap<>();
    public Map<String, Long> stats = new LinkedHashMap<>();
    public Set<String> discovered = new LinkedHashSet<>();
    public Set<String> kept = new LinkedHashSet<>();
    public Set<String> claimedTasks = new LinkedHashSet<>();
    public int combo;
    /** Only the rod item carrying this token works; claiming a replacement changes it. */
    public UUID rodToken;
    public String particles = "normal";
    public boolean sounds = true;

    public PlayerData() {}

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public int level(EnchantId id) {
        return enchants.getOrDefault(id.id, 0);
    }

    public long stat(String key) {
        return stats.getOrDefault(key, 0L);
    }

    public void addStat(String key) {
        stats.merge(key, 1L, Long::sum);
    }

    public int count(String item) {
        return storage.getOrDefault(item, 0);
    }
}
