package com.omnessempire.voidfishing.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/** Validated, immutable view of balance.yml, shared by the plugin and the economy simulation. */
public final class Balance {
    public record Item(String id, String category, String icon, long value, int weight, int min, int max,
                       boolean sellable, boolean rare) {}

    public record Part(String id, long crowns, Map<String, Integer> items) {}

    public record Task(String id, String stat, long target, String item, int amount) {}

    public record Tier(int level, long crownsPerHour, long crowns, Map<String, Integer> items) {}

    public static final class Enchant {
        public final EnchantId id;
        public final long unlockCatches;
        public final int maxLevel;
        private final Map<String, double[]> values;

        private Enchant(EnchantId id, long unlockCatches, int maxLevel, Map<String, double[]> values) {
            this.id = id;
            this.unlockCatches = unlockCatches;
            this.maxLevel = maxLevel;
            this.values = values;
        }

        /** Value at a level of 1..maxLevel. */
        public double value(String key, int level) {
            double[] list = values.get(key);
            if (list == null) throw new IllegalArgumentException(id.id + " has no value " + key);
            return list[Math.clamp(level, 1, maxLevel) - 1];
        }

        public java.util.Set<String> keys() {
            return values.keySet();
        }

        public int intValue(String key, int level) {
            return (int) Math.round(value(key, level));
        }

        public long costCrowns(int level) {
            return Math.round(value("cost-crowns", level));
        }

        public long costShards(int level) {
            return Math.round(value("cost-shards", level));
        }
    }

    /** Keys the code reads for each enchant; a missing one is reported at load, not mid-game. */
    private static final Map<EnchantId, List<String>> REQUIRED = Map.ofEntries(
            Map.entry(EnchantId.COIN_MAGNET, List.of("bonus")),
            Map.entry(EnchantId.DOUBLE_HOOK, List.of("chance")),
            Map.entry(EnchantId.APPRAISER, List.of("accuracy", "multiplier", "loss")),
            Map.entry(EnchantId.COMBO_REEL, List.of("window-bonus-ms", "pouch")),
            Map.entry(EnchantId.SAFECRACKER, List.of("reward", "shards", "max-steps", "time-ms")),
            Map.entry(EnchantId.CIRCUIT_HOOK, List.of("time-ms", "motor-parts", "shards", "industrial-chance", "variant")),
            Map.entry(EnchantId.KEYSMITH, List.of("time-ms", "reward", "decoys")),
            Map.entry(EnchantId.RELIC_FORGE, List.of("time-ms", "shards", "rare-chance")),
            Map.entry(EnchantId.OVERCHARGE, List.of("base", "growth", "safe-pulses", "max-pulses", "pulse-ms", "pulse-speedup", "shards")),
            Map.entry(EnchantId.TREASURE_MAP, List.of("time-ms", "reward", "shards", "radius", "attempts", "target-ms")),
            Map.entry(EnchantId.TIME_CAPSULE, List.of("length", "show-ms", "time-ms", "shards", "rare-chance")),
            Map.entry(EnchantId.CARGO_WINCH, List.of("time-ms", "drift-ms", "crowns", "materials", "shards", "edge-share")));

    public final double weightMoney;
    public final double weightItem;
    public final double weightSpecial;
    public final long moneyMin;
    public final long moneyMax;
    public final double shardChance;
    public final double preciseShardChance;
    public final int biteMinMs;
    public final int biteMaxMs;
    public final int reelWindowMs;
    public final int preciseStartMs;
    public final int preciseLengthMs;
    public final Map<String, Item> items;
    public final Map<String, Part> parts;
    public final Map<String, Task> tasks;
    public final List<Tier> tiers;
    private final Map<EnchantId, Enchant> enchants = new EnumMap<>(EnchantId.class);

    public Balance(ConfigurationSection c) {
        weightMoney = nonNegative(c, "catch.weights.money");
        weightItem = nonNegative(c, "catch.weights.item");
        weightSpecial = nonNegative(c, "catch.weights.special");
        check(weightMoney + weightItem > 0, "catch.weights: money + item must be above 0");
        moneyMin = (long) nonNegative(c, "catch.money.min");
        moneyMax = (long) nonNegative(c, "catch.money.max");
        check(moneyMax >= moneyMin, "catch.money: max is below min");
        shardChance = chance(c.getDouble("catch.shard-chance"), "catch.shard-chance");
        preciseShardChance = chance(c.getDouble("catch.precise-shard-chance"), "catch.precise-shard-chance");
        biteMinMs = positive(c, "timing.bite-delay-ms.min");
        biteMaxMs = positive(c, "timing.bite-delay-ms.max");
        check(biteMaxMs >= biteMinMs, "timing.bite-delay-ms: max is below min");
        reelWindowMs = positive(c, "timing.reel-window-ms");
        preciseStartMs = positive(c, "timing.precise-start-ms");
        preciseLengthMs = positive(c, "timing.precise-length-ms");
        check(preciseStartMs + preciseLengthMs <= reelWindowMs, "timing: the precise zone must end inside reel-window-ms");

        Map<String, Item> readItems = new LinkedHashMap<>();
        for (String id : section(c, "items").getKeys(false)) {
            ConfigurationSection s = section(c, "items." + id);
            int min = s.getInt("min", 1);
            int max = s.getInt("max", min);
            check(min >= 1 && max >= min, "items." + id + ": bad min/max");
            check(s.getLong("value") >= 0 && s.getInt("weight") >= 0, "items." + id + ": negative value or weight");
            readItems.put(id, new Item(id, s.getString("category", "material"), s.getString("icon", "PAPER"),
                    s.getLong("value"), s.getInt("weight"), min, max, s.getBoolean("sellable", true),
                    "rare".equals(s.getString("rarity"))));
        }
        items = java.util.Collections.unmodifiableMap(readItems);
        check(!drops().isEmpty(), "items: at least one item needs a weight above 0");
        for (String category : List.of("relic", "season1")) {
            check(category(category, false).size() > 0 && category(category, true).size() > 0,
                    "items: category " + category + " needs a common and a rare item");
        }
        check(items.containsKey("motor_part") && items.containsKey("industrial_motor"),
                "items: motor_part and industrial_motor are required");

        for (EnchantId id : EnchantId.values()) {
            ConfigurationSection s = section(c, "enchants." + id.id);
            int levels = s.getDoubleList("cost-crowns").size();
            check(levels >= 3, "enchants." + id.id + ": needs at least 3 levels");
            Map<String, double[]> values = new LinkedHashMap<>();
            for (String key : s.getKeys(false)) {
                if (!s.isList(key)) continue;
                double[] list = s.getDoubleList(key).stream().mapToDouble(Double::doubleValue).toArray();
                check(list.length == levels, "enchants." + id.id + "." + key + ": needs " + levels + " entries");
                for (double v : list) check(v >= 0 && Double.isFinite(v), "enchants." + id.id + "." + key + ": negative value");
                values.put(key, list);
            }
            List<String> required = new ArrayList<>(REQUIRED.get(id));
            required.add("cost-shards");
            for (String key : required) check(values.containsKey(key), "enchants." + id.id + "." + key + " is missing");
            for (String key : List.of("bonus", "chance", "loss", "accuracy", "rare-chance", "industrial-chance", "edge-share")) {
                if (key.equals("bonus") || !values.containsKey(key)) continue;
                for (double v : values.get(key)) chance(v, "enchants." + id.id + "." + key);
            }
            enchants.put(id, new Enchant(id, s.getLong("unlock-catches"), levels, values));
        }

        Map<String, Part> readParts = new LinkedHashMap<>();
        for (String id : List.of("frame", "reel", "motor")) {
            ConfigurationSection s = section(c, "winch.parts." + id);
            readParts.put(id, new Part(id, s.getLong("crowns"), itemCounts(s)));
        }
        parts = java.util.Collections.unmodifiableMap(readParts);
        Map<String, Task> readTasks = new LinkedHashMap<>();
        for (String id : section(c, "winch.tasks").getKeys(false)) {
            ConfigurationSection s = section(c, "winch.tasks." + id);
            String item = s.getString("item", "");
            check(items.containsKey(item), "winch.tasks." + id + ": unknown item " + item);
            readTasks.put(id, new Task(id, s.getString("stat", "catches"), s.getLong("target"), item, s.getInt("amount", 1)));
        }
        tasks = java.util.Collections.unmodifiableMap(readTasks);
        List<Tier> readTiers = new ArrayList<>();
        for (int level = 1; c.isConfigurationSection("winch.tiers." + level); level++) {
            ConfigurationSection s = section(c, "winch.tiers." + level);
            check(s.getLong("crowns-per-hour") > 0, "winch.tiers." + level + ": crowns-per-hour must be above 0");
            readTiers.add(new Tier(level, s.getLong("crowns-per-hour"), s.getLong("crowns"), itemCounts(s)));
        }
        check(!readTiers.isEmpty(), "winch.tiers: tier 1 is missing");
        tiers = List.copyOf(readTiers);
    }

    public Enchant enchant(EnchantId id) {
        return enchants.get(id);
    }

    public List<Item> drops() {
        return items.values().stream().filter(i -> i.weight > 0).toList();
    }

    public List<Item> category(String category) {
        return items.values().stream().filter(i -> i.category.equals(category)).toList();
    }

    public List<Item> category(String category, boolean rare) {
        return category(category).stream().filter(i -> i.rare == rare).toList();
    }

    private Map<String, Integer> itemCounts(ConfigurationSection s) {
        Map<String, Integer> result = new LinkedHashMap<>();
        ConfigurationSection list = s.getConfigurationSection("items");
        if (list != null) {
            for (String item : list.getKeys(false)) {
                check(items.containsKey(item), s.getCurrentPath() + ".items: unknown item " + item);
                check(list.getInt(item) > 0, s.getCurrentPath() + ".items." + item + " must be above 0");
                result.put(item, list.getInt(item));
            }
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    private static ConfigurationSection section(ConfigurationSection c, String path) {
        ConfigurationSection s = c.getConfigurationSection(path);
        check(s != null, path + " is missing");
        return s;
    }

    private static double nonNegative(ConfigurationSection c, String path) {
        double v = c.getDouble(path, -1);
        check(v >= 0, path + " must be 0 or more");
        return v;
    }

    private static int positive(ConfigurationSection c, String path) {
        int v = c.getInt(path);
        check(v > 0, path + " must be above 0");
        return v;
    }

    private static double chance(double v, String path) {
        check(v >= 0 && v <= 1, path + " must be between 0 and 1");
        return v;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException("balance.yml: " + message);
    }
}
