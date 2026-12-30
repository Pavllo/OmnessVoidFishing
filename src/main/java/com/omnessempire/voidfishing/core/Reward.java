package com.omnessempire.voidfishing.core;

import java.util.LinkedHashMap;
import java.util.Map;

public record Reward(long crowns, long shards, Map<String, Integer> items) {
    public static final Reward NONE = new Reward(0, 0, Map.of());

    public static Reward crowns(long amount) {
        return new Reward(amount, 0, Map.of());
    }

    public static Reward item(String id, int amount) {
        return new Reward(0, 0, Map.of(id, amount));
    }

    public Reward plus(Reward other) {
        Map<String, Integer> merged = new LinkedHashMap<>(items);
        other.items.forEach((k, v) -> merged.merge(k, v, Integer::sum));
        return new Reward(crowns + other.crowns, shards + other.shards, merged);
    }

    public Reward plusShards(long amount) {
        return new Reward(crowns, shards + amount, items);
    }

    public boolean isEmpty() {
        return crowns == 0 && shards == 0 && items.isEmpty();
    }
}
