package com.omnessempire.voidfishing.command;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import com.omnessempire.voidfishing.text.Voice;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /voidfishing, alias /vf. */
public final class VoidFishingCommand implements BasicCommand {
    private static final String ADMIN = "omnessvoidfishing.admin";
    private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final List<String> ADMIN_COMMANDS =
            List.of("help", "island", "dock", "area", "visuals", "reload", "backup", "migrate", "give", "enchant", "catch");

    private final VoidFishingPlugin plugin;
    /** Corners picked with /vf admin area pos1|pos2. */
    private final Map<UUID, Location[]> corners = new HashMap<>();

    public VoidFishingCommand(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String permission() {
        return "omnessvoidfishing.use";
    }

    private void say(CommandSender to, String key, Map<String, ?> args) {
        plugin.messages().chat(to, key, args);
    }

    private void say(CommandSender to, String key) {
        plugin.messages().chat(to, key);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String first = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (first) {
            case "" -> {
                Player player = player(sender);
                if (player != null) plugin.menus().openMain(player);
            }
            case "lang" -> language(sender, args);
            case "admin" -> {
                if (!sender.hasPermission(ADMIN)) say(sender, "msg.no-permission");
                else admin(sender, args);
            }
            default -> say(sender, "help.player");
        }
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) return player;
        say(sender, "msg.players-only");
        return null;
    }

    private void language(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null) return;
        PlayerData data = plugin.players().require(player);
        if (data == null) return;
        if (args.length < 2 || !VoidFishingPlugin.LANGUAGES.contains(args[1].toLowerCase(Locale.ROOT))) {
            say(sender, "admin.usage", Map.of("usage", "/vf lang hr|en"));
            return;
        }
        plugin.setLanguage(player, data, args[1].toLowerCase(Locale.ROOT));
    }

    private void admin(CommandSender sender, String[] args) {
        switch (args.length < 2 ? "help" : args[1].toLowerCase(Locale.ROOT)) {
            case "island" -> island(sender, args);
            case "dock" -> dock(sender, args);
            case "area" -> area(sender, args);
            case "visuals" -> visuals(sender, args);
            case "reload" -> {
                String problem = plugin.reload();
                if (problem == null) say(sender, "admin.reloaded");
                else say(sender, "admin.reload-failed", Map.of("reason", problem));
            }
            case "backup" -> plugin.store().backup().whenComplete((path, error) -> plugin.sync(() -> {
                if (error != null) failed(sender, error);
                else say(sender, "admin.backup-done", Map.of("path", relative(path)));
            }));
            case "migrate" -> migrate(sender, args);
            case "give" -> give(sender, args);
            case "enchant" -> enchant(sender, args);
            case "catch" -> force(sender, args);
            default -> say(sender, "help.admin");
        }
    }

    private String relative(java.nio.file.Path path) {
        return plugin.dataPath().relativize(path).toString();
    }

    private void failed(CommandSender sender, Throwable error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        plugin.getLogger().log(Level.WARNING, "Admin command failed", cause);
        say(sender, "admin.failed", Map.of("reason", String.valueOf(cause.getMessage())));
    }

    private void usage(CommandSender sender, String usage) {
        say(sender, "admin.usage", Map.of("usage", usage));
    }

    private IslandData find(CommandSender sender, String id) {
        IslandData island = plugin.islands().get(id.toLowerCase(Locale.ROOT));
        if (island == null) say(sender, "admin.no-island", Map.of("island", id));
        return island;
    }

    private Player online(CommandSender sender, String name) {
        Player player = plugin.getServer().getPlayerExact(name);
        if (player == null) say(sender, "admin.not-online", Map.of("player", name));
        return player;
    }

    private static String box(IslandData.Box b) {
        return b.minX() + " " + b.minY() + " " + b.minZ() + " → " + b.maxX() + " " + b.maxY() + " " + b.maxZ();
    }

    // Islands

    private void island(CommandSender sender, String[] args) {
        String action = args.length < 3 ? "" : args[2].toLowerCase(Locale.ROOT);
        switch (action) {
            case "create" -> {
                Player player = player(sender);
                if (player == null) return;
                String id = args.length < 4 ? "" : args[3].toLowerCase(Locale.ROOT);
                int radius = args.length < 5 ? 50 : number(args[4], 5, 500);
                if (!ID.matcher(id).matches() || radius < 0) {
                    usage(sender, "/vf admin island create <id> [5-500]");
                    return;
                }
                // The disk check also finds an island that failed to load, so its file is never overwritten.
                plugin.store().islandExists(id).whenComplete((exists, error) -> plugin.sync(() -> {
                    if (error != null) failed(sender, error);
                    else if (exists || plugin.islands().get(id) != null) say(sender, "admin.island-exists", Map.of("island", id));
                    else create(player, id, radius);
                }));
            }
            case "list" -> {
                List<IslandData> all = plugin.islands().all();
                Voice voice = plugin.messages().voice(sender);
                List<Component> lines = new ArrayList<>(voice.lore("admin.island-count", Map.of("count", all.size())));
                for (IslandData i : all) {
                    lines.addAll(voice.lore("admin.island-line", Map.of("island", i.id, "owner", i.members.getOrDefault(i.owner, "?"), "count", i.members.size())));
                }
                plugin.messages().chat(sender, lines);
            }
            case "info" -> {
                IslandData i = args.length < 4 ? null : find(sender, args[3]);
                if (args.length < 4) usage(sender, "/vf admin island info <id>");
                if (i == null) return;
                String none = plugin.messages().voice(sender).raw("word.none");
                say(sender, "admin.island-info", Map.of("island", i.id, "owner", i.members.getOrDefault(i.owner, "?"),
                        "members", String.join(", ", i.members.values()), "world", i.world, "region", box(i.region),
                        "dock", i.dock == null ? none : (int) Math.floor(i.dock[0]) + " " + (int) Math.floor(i.dock[1]) + " " + (int) Math.floor(i.dock[2]),
                        "area", i.fishingArea == null ? none : box(i.fishingArea), "level", i.winchTier));
            }
            case "addmember", "owner", "removemember" -> {
                if (args.length < 5) {
                    usage(sender, "/vf admin island " + action + " <id> <player>");
                    return;
                }
                IslandData i = find(sender, args[3]);
                if (i != null) member(sender, i, action, args[4]);
            }
            case "delete" -> {
                IslandData i = args.length < 4 ? null : find(sender, args[3]);
                if (args.length < 4) usage(sender, "/vf admin island delete <id> confirm");
                if (i == null) return;
                if (args.length < 5 || !args[4].equalsIgnoreCase("confirm")) {
                    say(sender, "admin.island-delete-confirm", Map.of("island", i.id, "level", i.winchTier,
                            "amount", plugin.messages().voice(sender).crowns(i.treasuryCrowns())));
                    return;
                }
                plugin.menus().shutdown();
                plugin.islands().remove(i);
                say(sender, "admin.island-deleted", Map.of("island", i.id));
            }
            default -> usage(sender, "/vf admin island create|list|info|owner|addmember|removemember|delete");
        }
    }

    private void create(Player player, String id, int radius) {
        Location at = player.getLocation();
        IslandData island = new IslandData();
        island.id = id;
        island.owner = player.getUniqueId();
        island.members.put(player.getUniqueId(), player.getName());
        island.world = at.getWorld().getName();
        island.region = IslandData.Box.of(at.getBlockX() - radius, at.getWorld().getMinHeight(), at.getBlockZ() - radius,
                at.getBlockX() + radius, at.getWorld().getMaxHeight(), at.getBlockZ() + radius);
        plugin.islands().add(island);
        say(player, "admin.island-created", Map.of("island", id, "region", box(island.region), "usage", "/vf admin dock set " + id));
    }

    private void member(CommandSender sender, IslandData island, String action, String name) {
        if (action.equals("removemember")) {
            UUID id = island.members.entrySet().stream().filter(e -> e.getValue().equalsIgnoreCase(name)).map(Map.Entry::getKey).findFirst().orElse(null);
            if (id == null || id.equals(island.owner)) {
                say(sender, id == null ? "admin.not-a-member" : "admin.owner-stays", Map.of("player", name, "island", island.id));
                return;
            }
            island.members.remove(id);
        } else {
            Player target = online(sender, name);
            if (target == null) return;
            island.members.put(target.getUniqueId(), target.getName());
            if (action.equals("owner")) island.owner = target.getUniqueId();
        }
        plugin.islands().save(island);
        say(sender, "admin.members-saved", Map.of("island", island.id, "owner", island.members.get(island.owner), "members", String.join(", ", island.members.values())));
    }

    private void dock(CommandSender sender, String[] args) {
        String action = args.length < 3 ? "" : args[2].toLowerCase(Locale.ROOT);
        if (args.length < 4 || !List.of("set", "public").contains(action)) {
            usage(sender, "/vf admin dock set <id> [4-64] | dock public <id> true|false");
            return;
        }
        IslandData island = find(sender, args[3]);
        if (island == null) return;
        if (action.equals("public")) {
            island.publicDock = args.length > 4 && args[4].equalsIgnoreCase("true");
            plugin.islands().save(island);
            say(sender, island.publicDock ? "admin.dock-public" : "admin.dock-private", Map.of("island", island.id));
            return;
        }
        Player player = player(sender);
        if (player == null) return;
        int radius = args.length < 5 ? plugin.settings().areaRadius() : number(args[4], 4, 64);
        if (radius < 0) {
            usage(sender, "/vf admin dock set <id> [4-64]");
            return;
        }
        Location at = player.getLocation();
        if (!at.getWorld().getName().equals(island.world)) {
            say(sender, "admin.wrong-world", Map.of("world", island.world));
            return;
        }
        island.dock = new double[] {at.getX(), at.getY(), at.getZ()};
        island.dockYaw = at.getYaw();
        island.fishingArea = IslandData.Box.of(at.getBlockX() - radius, at.getBlockY() - 64, at.getBlockZ() - radius,
                at.getBlockX() + radius, at.getBlockY() - 1, at.getBlockZ() + radius);
        plugin.islands().save(island);
        say(sender, "admin.dock-saved", Map.of("island", island.id, "dock", at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ(), "area", box(island.fishingArea)));
    }

    private void area(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null) return;
        String action = args.length < 3 ? "" : args[2].toLowerCase(Locale.ROOT);
        Location[] picked = corners.computeIfAbsent(player.getUniqueId(), k -> new Location[2]);
        Location at = player.getLocation();
        switch (action) {
            case "pos1", "pos2" -> {
                picked[action.equals("pos1") ? 0 : 1] = at;
                say(sender, "admin.corner", Map.of("name", action, "place", at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ()));
            }
            case "set" -> {
                IslandData island = args.length < 4 ? null : find(sender, args[3]);
                if (args.length < 4) usage(sender, "/vf admin area set <id>");
                if (island == null) return;
                if (island.dock == null || picked[0] == null || picked[1] == null || picked[0].getWorld() != picked[1].getWorld()
                        || !picked[0].getWorld().getName().equals(island.world)) {
                    say(sender, "admin.corners-missing");
                    return;
                }
                IslandData.Box box = IslandData.Box.of(picked[0].getBlockX(), picked[0].getBlockY(), picked[0].getBlockZ(),
                        picked[1].getBlockX(), picked[1].getBlockY(), picked[1].getBlockZ());
                double holdY = island.dock[1] - plugin.settings().depth();
                if (holdY < box.minY()) {
                    say(sender, "admin.area-shallow", Map.of("height", (int) Math.floor(holdY)));
                    return;
                }
                island.fishingArea = box;
                plugin.islands().save(island);
                say(sender, "admin.area-saved", Map.of("island", island.id, "area", box(box)));
            }
            default -> usage(sender, "/vf admin area pos1 | pos2 | set <id>");
        }
    }

    // Server

    private void visuals(CommandSender sender, String[] args) {
        String mode = args.length < 3 ? "" : args[2].toLowerCase(Locale.ROOT);
        switch (mode) {
            case "vanilla" -> {
                plugin.setVisuals(false);
                say(sender, "admin.visuals-vanilla");
            }
            case "full" -> {
                plugin.setVisuals(true);
                say(sender, "admin.visuals-full");
                String problem = plugin.settings().packProblem();
                if (problem != null) say(sender, problem);
            }
            default -> usage(sender, "/vf admin visuals vanilla|full");
        }
    }

    private void migrate(CommandSender sender, String[] args) {
        if (args.length < 3 || !args[2].equalsIgnoreCase("sqlite")) {
            usage(sender, "/vf admin migrate sqlite");
            return;
        }
        say(sender, "admin.migrating");
        // Queue the newest state first; later saves wait behind the migration and reach the new backend.
        plugin.players().saveAll();
        plugin.islands().saveDirty();
        plugin.store().migrateToSqlite().whenComplete((m, error) -> plugin.sync(() -> {
            if (error != null) {
                failed(sender, error);
                say(sender, "admin.migrate-kept");
                return;
            }
            plugin.rememberStorageType("sqlite");
            var voice = plugin.messages().voice(sender);
            say(sender, "admin.migrated", Map.of("players", m.players(), "islands", m.islands(), "crowns", m.crowns(), "shards", m.shards(), "path", relative(m.backup())));
        }));
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 5) {
            usage(sender, "/vf admin give <player> crowns|shards|<item> <amount>");
            return;
        }
        Player target = online(sender, args[2]);
        if (target == null) return;
        PlayerData data = plugin.players().get(target);
        String what = args[3].toLowerCase(Locale.ROOT);
        int amount = number(args[4], 1, 1_000_000);
        boolean currency = what.equals("crowns") || what.equals("shards");
        if (data == null || amount < 0 || !currency && !plugin.balance().items.containsKey(what)) {
            usage(sender, "/vf admin give <player> crowns|shards|<item> <1-1000000>");
            return;
        }
        Reward reward = what.equals("crowns") ? Reward.crowns(amount) : what.equals("shards") ? Reward.NONE.plusShards(amount) : Reward.item(what, amount);
        Economy.grant(data, reward);
        plugin.players().save(data);
        plugin.getLogger().info(sender.getName() + " gave " + target.getName() + " " + amount + " " + what);
        say(sender, "admin.given", Map.of("player", target.getName(), "reward", plugin.messages().voice(sender).gains(reward)));
        if (target != sender) say(target, "msg.received", Map.of("reward", plugin.messages().voice(target).gains(reward)));
    }

    private void enchant(CommandSender sender, String[] args) {
        EnchantId id = args.length < 5 ? null : EnchantId.byId(args[3].toLowerCase(Locale.ROOT)).orElse(null);
        int level = args.length < 5 ? -1 : number(args[4], 0, id == null ? 0 : plugin.balance().enchant(id).maxLevel);
        if (id == null || level < 0) {
            usage(sender, "/vf admin enchant <player> <enchant> <level>");
            return;
        }
        Player target = online(sender, args[2]);
        PlayerData data = target == null ? null : plugin.players().require(target);
        if (data == null) return;
        if (level == 0) data.enchants.remove(id.id);
        else data.enchants.put(id.id, level);
        plugin.players().save(data);
        plugin.rods().refresh(target);
        plugin.getLogger().info(sender.getName() + " set " + id.id + " of " + target.getName() + " to " + level);
        say(sender, "admin.enchant-set", Map.of("player", target.getName(), "enchant", plugin.messages().voice(sender).enchant(id, level)));
    }

    private void force(CommandSender sender, String[] args) {
        EnchantId id = args.length < 4 ? null : EnchantId.byId(args[3].toLowerCase(Locale.ROOT)).filter(e -> e.special).orElse(null);
        if (id == null) {
            usage(sender, "/vf admin catch <player> <enchant>");
            return;
        }
        Player target = online(sender, args[2]);
        if (target == null) return;
        plugin.fishing().force(target, id);
        say(sender, "admin.catch-set", Map.of("player", target.getName(), "enchant", plugin.messages().voice(sender).enchant(id)));
    }

    /** @return -1 when the text is not a whole number inside the range */
    private static int number(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            return value < min || value > max ? -1 : value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean admin = source.getSender().hasPermission(ADMIN);
        List<String> path = List.of(args).subList(0, Math.max(0, args.length - 1)).stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        Stream<String> options;
        if (path.isEmpty()) options = admin ? Stream.of("lang", "help", "admin") : Stream.of("lang", "help");
        else if (path.getFirst().equals("lang") && path.size() == 1) options = VoidFishingPlugin.LANGUAGES.stream();
        else if (!admin || !path.getFirst().equals("admin")) options = Stream.empty();
        else if (path.size() == 1) options = ADMIN_COMMANDS.stream();
        else options = adminOptions(path.subList(1, path.size()));
        return options.filter(o -> o.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    private Stream<String> adminOptions(List<String> path) {
        Stream<String> islands = plugin.islands().all().stream().map(i -> i.id);
        Stream<String> online = plugin.getServer().getOnlinePlayers().stream().map(Player::getName);
        int depth = path.size();
        return switch (path.getFirst()) {
            case "island" -> depth == 1 ? Stream.of("create", "list", "info", "owner", "addmember", "removemember", "delete")
                    : depth == 2 && !path.get(1).equals("create") ? islands : depth == 3 && path.get(1).matches("owner|addmember|removemember") ? online : Stream.empty();
            case "dock" -> depth == 1 ? Stream.of("set", "public") : depth == 2 ? islands
                    : depth == 3 && path.get(1).equals("public") ? Stream.of("true", "false") : Stream.empty();
            case "area" -> depth == 1 ? Stream.of("pos1", "pos2", "set") : depth == 2 && path.get(1).equals("set") ? islands : Stream.empty();
            case "visuals" -> depth == 1 ? Stream.of("vanilla", "full") : Stream.empty();
            case "migrate" -> depth == 1 ? Stream.of("sqlite") : Stream.empty();
            case "give" -> {
                List<String> things = new ArrayList<>(List.of("crowns", "shards"));
                plugin.balance().items.values().stream().map(Balance.Item::id).forEach(things::add);
                yield depth == 1 ? online : depth == 2 ? things.stream() : Stream.empty();
            }
            case "enchant" -> depth == 1 ? online : depth == 2 ? Stream.of(EnchantId.values()).map(e -> e.id) : Stream.empty();
            case "catch" -> depth == 1 ? online : depth == 2 ? EnchantId.specials().stream().map(e -> e.id) : Stream.empty();
            default -> Stream.empty();
        };
    }
}
