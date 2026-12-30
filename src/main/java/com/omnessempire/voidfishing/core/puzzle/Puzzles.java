package com.omnessempire.voidfishing.core.puzzle;

import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Loot;
import com.omnessempire.voidfishing.core.Reward;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Builds the challenge for a special catch from balance.yml. */
public final class Puzzles {
    private Puzzles() {}

    public static Puzzle create(Balance balance, EnchantId type, int level, RandomGenerator random) {
        Balance.Enchant e = balance.enchant(type);
        return switch (type) {
            case SAFECRACKER -> new SafePuzzle(level, e.intValue("time-ms", level), e.intValue("max-steps", level),
                    e.intValue("reward", level), e.intValue("shards", level), random);
            case CIRCUIT_HOOK -> {
                boolean industrial = random.nextDouble() < e.value("industrial-chance", level);
                Reward motor = industrial ? Reward.item("industrial_motor", 1) : Reward.item("motor_part", e.intValue("motor-parts", level));
                yield PipePuzzle.circuit(level, e.intValue("time-ms", level), e.intValue("variant", level), industrial,
                        motor.plusShards(e.intValue("shards", level)), random);
            }
            case KEYSMITH -> new KeyPuzzle(level, e.intValue("time-ms", level), e.intValue("decoys", level),
                    Reward.NONE.plusShards(e.intValue("reward", level)), random);
            case RELIC_FORGE -> new RelicPuzzle(level, e.intValue("time-ms", level), collectible(balance, e, "relic", level, random), random);
            case OVERCHARGE -> new OverchargePuzzle(level, e.value("base", level), e.value("growth", level),
                    e.intValue("safe-pulses", level), e.intValue("max-pulses", level), e.intValue("pulse-ms", level),
                    e.value("pulse-speedup", level), e.intValue("shards", level), random);
            // The map itself pays nothing: the treasure is booked when it is reeled in.
            case TREASURE_MAP -> PipePuzzle.map(level, e.intValue("time-ms", level), Reward.NONE, random);
            case TIME_CAPSULE -> new CapsulePuzzle(level, e.intValue("length", level), e.intValue("show-ms", level),
                    e.intValue("time-ms", level), collectible(balance, e, "season1", level, random), random);
            case CARGO_WINCH -> {
                double share = e.value("edge-share", level);
                Loot loot = new Loot(balance, random);
                int count = e.intValue("materials", level);
                Map<CranePuzzle.Bin, Reward> full = new EnumMap<>(CranePuzzle.Bin.class);
                full.put(CranePuzzle.Bin.CROWNS, Reward.crowns(e.intValue("crowns", level)));
                full.put(CranePuzzle.Bin.MATERIALS, materials(loot, count));
                full.put(CranePuzzle.Bin.SHARDS, Reward.NONE.plusShards(e.intValue("shards", level)));
                Map<CranePuzzle.Bin, Reward> edge = new EnumMap<>(CranePuzzle.Bin.class);
                edge.put(CranePuzzle.Bin.CROWNS, Reward.crowns(atLeastOne(e.intValue("crowns", level) * share)));
                edge.put(CranePuzzle.Bin.MATERIALS, materials(loot, (int) atLeastOne(count * share)));
                edge.put(CranePuzzle.Bin.SHARDS, Reward.NONE.plusShards(atLeastOne(e.intValue("shards", level) * share)));
                yield new CranePuzzle(level, e.intValue("time-ms", level), e.intValue("drift-ms", level), full, edge, random);
            }
            default -> throw new IllegalArgumentException(type.id + " has no challenge");
        };
    }

    public static Reward treasure(Balance balance, int level) {
        Balance.Enchant e = balance.enchant(EnchantId.TREASURE_MAP);
        return new Reward(e.intValue("reward", level), e.intValue("shards", level), Map.of());
    }

    private static long atLeastOne(double value) {
        return Math.max(1, Math.round(value));
    }

    private static Reward collectible(Balance balance, Balance.Enchant e, String category, int level, RandomGenerator random) {
        List<Balance.Item> pool = balance.category(category, random.nextDouble() < e.value("rare-chance", level));
        return Reward.item(pool.get(random.nextInt(pool.size())).id(), 1).plusShards(e.intValue("shards", level));
    }

    private static Reward materials(Loot loot, int count) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) items.merge(loot.rollItem().item(), 1, Integer::sum);
        return new Reward(0, 0, items);
    }
}
