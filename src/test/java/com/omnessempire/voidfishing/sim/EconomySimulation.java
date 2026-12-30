package com.omnessempire.voidfishing.sim;

import com.omnessempire.voidfishing.TestFiles;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.Loot;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import com.omnessempire.voidfishing.core.puzzle.Puzzles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import org.bukkit.configuration.ConfigurationSection;

/** Plays solo players through the real Loot and Economy classes with the shipped balance.yml. */
public final class EconomySimulation {
    /** Hours are active playing time. */
    public record Run(double firstEnchant, double winch, double crownsPerHour, double cashPerHour, double catchesPerHour) {}

    private final Balance balance;
    private final ConfigurationSection c;

    public EconomySimulation(Balance balance, ConfigurationSection assumptions) {
        this.balance = balance;
        this.c = assumptions;
    }

    public List<Run> runAll() {
        List<Run> runs = new ArrayList<>();
        for (int i = 0; i < c.getInt("players"); i++) {
            runs.add(run(RandomGeneratorFactory.of("L64X128MixRandom").create(c.getLong("seed") + i)));
        }
        return runs;
    }

    private double pick(RandomGenerator r, String key) {
        return r.nextDouble(c.getDouble(key + ".min"), c.getDouble(key + ".max"));
    }

    private Run run(RandomGenerator r) {
        Loot loot = new Loot(balance, r);
        Economy economy = new Economy(balance);
        PlayerData p = new PlayerData(UUID.randomUUID(), "sim");
        IslandData island = new IslandData();
        island.owner = p.uuid;
        island.members.put(p.uuid, "sim");
        double precise = pick(r, "precise-rate");
        double success = pick(r, "challenge-success");
        // Some players rush the winch, others collect enchants first.
        int wanted = r.nextInt(2, 7);
        double ms = 0;
        double first = Double.NaN;
        long earned = 0;
        long cash = 0;
        long catches = 0;
        double limit = c.getDouble("max-hours") * 3_600_000;
        while (ms < limit && island.winchTier == 0) {
            ms += (c.getInt("cast-ms") + r.nextInt(balance.biteMinMs, balance.biteMaxMs + 1) + balance.preciseStartMs
                    + balance.preciseLengthMs / 2.0 + c.getInt("recast-ms")) / (1 - c.getDouble("idle-share"));
            if (r.nextDouble() < c.getDouble("missed-rate")) {
                p.combo = 0;
                continue;
            }
            Loot.Result result = loot.resolve(p, new Loot.Catch(loot.roll(p)), r.nextDouble() < precise);
            catches++;
            Reward got = result.total();
            if (result.special() != null) {
                ms += c.getInt("challenge-ms");
                if (r.nextDouble() < success) {
                    got = got.plus(challenge(result.special(), p, r));
                }
            }
            earned += got.crowns() + economy.value(got.items());
            cash += got.crowns();
            if (catches % 10 == 0) {
                shop(p, economy, island, wanted);
                if (Double.isNaN(first) && !p.enchants.isEmpty()) first = ms;
            }
        }
        double hours = ms / 3_600_000;
        return new Run(first / 3_600_000, island.winchTier > 0 ? hours : Double.POSITIVE_INFINITY, earned / hours, cash / hours, catches / hours);
    }

    /** Average pay of a solved challenge, taken from the real reward definitions. */
    private Reward challenge(EnchantId type, PlayerData p, RandomGenerator r) {
        int level = p.level(type);
        Balance.Enchant e = balance.enchant(type);
        Reward reward = switch (type) {
            case SAFECRACKER -> new Reward(e.intValue("reward", level), e.intValue("shards", level), Map.of());
            case CIRCUIT_HOOK -> Reward.item("motor_part", e.intValue("motor-parts", level)).plusShards(e.intValue("shards", level));
            case KEYSMITH -> Reward.NONE.plusShards(e.intValue("reward", level));
            case RELIC_FORGE, TIME_CAPSULE -> {
                List<Balance.Item> pool = balance.category(type == EnchantId.RELIC_FORGE ? "relic" : "season1", r.nextDouble() < e.value("rare-chance", level));
                yield Reward.item(pool.get(r.nextInt(pool.size())).id(), 1).plusShards(e.intValue("shards", level));
            }
            // A cautious player takes the last pulse that cannot burst.
            case OVERCHARGE -> Reward.crowns(Math.round(e.value("base", level) * Math.pow(e.value("growth", level), e.value("safe-pulses", level))));
            case TREASURE_MAP -> Puzzles.treasure(balance, level);
            case CARGO_WINCH -> Reward.crowns(e.intValue("crowns", level));
            default -> throw new IllegalStateException();
        };
        Economy.grant(p, reward);
        return reward;
    }

    private void shop(PlayerData p, Economy economy, IslandData island, int wanted) {
        balance.tasks.keySet().forEach(t -> economy.claimTask(p, t));
        // Sell what the remaining winch parts do not need.
        Map<String, Integer> spare = new HashMap<>(economy.sellable(p));
        balance.parts.values().stream().filter(part -> !island.winchParts.contains(part.id()))
                .forEach(part -> part.items().forEach((item, n) -> spare.computeIfPresent(item, (k, had) -> had > n ? had - n : null)));
        if (!spare.isEmpty()) economy.sell(p, spare);
        for (EnchantId id : EnchantId.values()) {
            if (p.enchants.size() >= wanted) break;
            if (p.level(id) == 0) economy.buyEnchant(p, id, 0);
        }
        // Magnet pays for itself, so everybody takes one more level.
        if (p.enchants.size() >= wanted && p.level(EnchantId.COIN_MAGNET) == 1) economy.buyEnchant(p, EnchantId.COIN_MAGNET, 1);
        if (p.enchants.size() >= wanted) balance.parts.keySet().forEach(part -> economy.installPart(p, island, part));
    }

    static double quantile(List<Run> runs, java.util.function.ToDoubleFunction<Run> f, double q) {
        double[] sorted = runs.stream().mapToDouble(f).sorted().toArray();
        return sorted[(int) Math.round(q * (sorted.length - 1))];
    }

    public static void main(String[] args) throws Exception {
        ConfigurationSection c = TestFiles.yaml("balance.yml").getConfigurationSection("simulation");
        Balance balance = TestFiles.balance();
        List<Run> runs = new EconomySimulation(balance, c).runAll();
        StringBuilder t = new StringBuilder("# Simulacija ekonomije\n\nGenerira `./gradlew simulateEconomy` iz `balance.yml`, istim klasama kojima se koristi plugin.\n\n");
        t.append("| ").append(runs.size()).append(" solo igrača | 10% | medijan | 90% | raspon |\n|---|---|---|---|---|\n");
        row(t, runs, "Prvi enchant (min)", r -> r.firstEnchant * 60, "%.0f");
        row(t, runs, "Prvo vitlo (h)", Run::winch, "%.1f");
        row(t, runs, "Krune na sat, s vrijednošću materijala", Run::crownsPerHour, "%.0f");
        row(t, runs, "Krune na sat, samo novac", Run::cashPerHour, "%.0f");
        row(t, runs, "Ulova na sat", Run::catchesPerHour, "%.0f");
        double hourly = quantile(runs, Run::crownsPerHour, 0.5);
        long winch = balance.tiers.getFirst().crownsPerHour();
        t.append(String.format(Locale.ROOT, "%nPočetno vitlo: %d Kruna/h = **%.1f%%** aktivne satnice. Aktivna satnica uključuje prodaju svih materijala.%n", winch, 100.0 * winch / hourly));
        t.append(String.format(Locale.ROOT, """

                ## Pretpostavke

                - Zabačaj %d ms, čekanje %d–%d ms, ponovni zabačaj %d ms, %.0f%% vremena izvan pecanja.
                - Preciznih povlačenja %.0f–%.0f%%, propuštenih ulova %.0f%%, riješenih izazova %.0f–%.0f%%, trajanje izazova %d s.
                - Igrač prvo uzme 2–6 enchanta, zatim štedi za vitlo. Materijale potrebne za vitlo ne prodaje.
                - Procjenitelj se ne kocka, a Preopterećenje se isplaćuje na zadnjem sigurnom pulsu.
                - Industrijski motor se ne računa. Sjeme generatora: %d.

                Ovo je model, a ne mjerenje stvarnih igrača.
                """, c.getInt("cast-ms"), balance.biteMinMs, balance.biteMaxMs, c.getInt("recast-ms"), c.getDouble("idle-share") * 100,
                c.getDouble("precise-rate.min") * 100, c.getDouble("precise-rate.max") * 100, c.getDouble("missed-rate") * 100,
                c.getDouble("challenge-success.min") * 100, c.getDouble("challenge-success.max") * 100, c.getInt("challenge-ms") / 1000, c.getLong("seed")));
        System.out.print(t);
        if (args.length > 0) Files.writeString(Path.of(args[0]), t.toString());
    }

    private static void row(StringBuilder t, List<Run> runs, String name, java.util.function.ToDoubleFunction<Run> f, String format) {
        t.append("| ").append(name);
        for (double q : new double[] {0.1, 0.5, 0.9}) t.append(" | ").append(String.format(Locale.ROOT, format, quantile(runs, f, q)));
        t.append(" | ").append(String.format(Locale.ROOT, format, quantile(runs, f, 0))).append("–").append(String.format(Locale.ROOT, format, quantile(runs, f, 1))).append(" |\n");
    }
}
