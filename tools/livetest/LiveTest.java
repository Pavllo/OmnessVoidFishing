package livetest;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.*;
import com.omnessempire.voidfishing.core.puzzle.*;
import com.omnessempire.voidfishing.gui.ChallengeMenu;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.BooleanSupplier;
import net.minecraft.world.inventory.ContainerInput;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Plays the plugin on a real server through real packets, prints PASS/FAIL lines and stops the server. */
public final class LiveTest extends JavaPlugin {
    private static final float YAW = 0, PITCH = 0;
    private VoidFishingPlugin vf;
    private World world;
    private int passed, failed;

    @Override
    public void onEnable() {
        vf = (VoidFishingPlugin) getServer().getPluginManager().getPlugin("OmnessVoidFishing");
        getServer().getScheduler().runTaskLater(this, () -> new Thread(this::script, "livetest").start(), 20);
    }

    private <T> T main(Callable<T> task) {
        try {
            return getServer().getScheduler().callSyncMethod(this, task).get();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void check(String what, boolean ok) {
        if (ok) passed++;
        else failed++;
        System.out.println("LIVETEST " + (ok ? "PASS " : "FAIL ") + what);
    }

    private static boolean await(long ms, BooleanSupplier condition) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            if (condition.getAsBoolean()) return true;
            sleep(10);
        }
        return condition.getAsBoolean();
    }

    private void console(String command) {
        main(() -> getServer().dispatchCommand(getServer().getConsoleSender(), command));
        sleep(60);
    }

    private Player player(Bot bot) {
        return main(() -> getServer().getPlayerExact(bot.name));
    }

    private PlayerData data(Bot bot) {
        return main(() -> vf.players().get(getServer().getPlayerExact(bot.name)));
    }

    private String phase(Bot bot) {
        return main(() -> vf.fishing().phase(getServer().getPlayerExact(bot.name)));
    }

    private static Object field(Object of, String name) {
        try {
            Class<?> c = of.getClass();
            while (true) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(of);
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private Bot join(String name) throws Exception {
        Bot bot = new Bot(name, getServer().getPort());
        if (!await(15000, () -> bot.playing || bot.kicked != null) || bot.kicked != null) throw new IllegalStateException("join failed: " + bot.kicked);
        await(5000, () -> data(bot) != null);
        home(bot);
        return bot;
    }

    private void home(Bot bot) {
        main(() -> getServer().getPlayerExact(bot.name).teleport(new Location(world, bot.name.equals("Tester") ? 0.5 : -2.5, 100, 2.5, YAW, 0)));
        sleep(150);
    }

    private boolean castAndWait(Bot bot, String phase) {
        sleep(450);
        bot.use(YAW, PITCH);
        return await(6000, () -> phase(bot).equals(phase));
    }

    private void menu(Bot bot, int... path) {
        bot.command("vf");
        await(2000, () -> bot.title != null);
        sleep(80);
        for (int slot : path) {
            int before = bot.windowId;
            bot.click(slot);
            await(2000, () -> bot.windowId != before);
            sleep(80);
        }
    }

    private void shut(Bot bot) {
        bot.close();
        sleep(100);
    }

    private static String plain(net.minecraft.world.item.ItemStack item) {
        return item == null ? "" : item.getHoverName().getString();
    }

    private String text(String key) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(vf.messages().voice(getServer().getConsoleSender()).text(key));
    }

    private void script() {
        try {
            world = getServer().getWorlds().getFirst();
            main(() -> {
                world.setGameRule(GameRules.SPAWN_MOBS, false);
                world.setSpawnLocation(0, 100, 0);
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 3; z++) world.getBlockAt(x, 99, z).setType(Material.STONE);
                return null;
            });
            Bot a = join("Tester");
            main(() -> { getServer().getPlayerExact("Tester").setOp(true); return null; });
            rod(a);
            hologram(a);
            if (!"2".equals(System.getProperty("livetest.part"))) {
                fishing(a);
                enchants(a);
                for (EnchantId id : EnchantId.specials()) challenge(a, id);
            }
            if (!"1".equals(System.getProperty("livetest.part"))) {
                a = endings(a);
                theft(a);
                sell(a);
                winch(a);
                settings(a);
                visitors(a);
                visuals(a);
                persistence(a);
            }
            looks();
        } catch (Throwable t) {
            t.printStackTrace();
            check("script finished: " + t, false);
        }
        System.out.println("LIVETEST DONE passed=" + passed + " failed=" + failed);
        main(() -> { getServer().shutdown(); return null; });
    }

    /** Looks at everything the bots have seen so far. */
    private void looks() {
        var voice = vf.messages().voice(getServer().getConsoleSender());
        List<String> theme = java.util.stream.Stream.of("num", "text", "muted", "err").map(s -> voice.styled(s, "x").color().toString().toLowerCase(Locale.ROOT)).toList();
        check("windows, chat, action bar and displays use only the four colours " + theme + ": " + Bot.colours,
                Bot.colours.keySet().containsAll(List.of("chat", "action bar", "display")) && Bot.colours.size() > 10
                        && Bot.colours.values().stream().allMatch(c -> c.contains(theme.getFirst()) && theme.containsAll(c)));
    }

    /** Hooks, markers and signs of fishing, without the holograms above the docks. */
    private List<Entity> leftovers() {
        return main(() -> world.getEntitiesByClasses(TextDisplay.class, FishHook.class).stream()
                .filter(e -> getServer().getOnlinePlayers().stream().noneMatch(p -> e.equals(vf.holograms().of(p)))).toList());
    }

    private TextDisplay sign(Bot bot) {
        return main(() -> vf.holograms().of(getServer().getPlayerExact(bot.name)));
    }

    private void hologram(Bot a) {
        await(2000, () -> sign(a) != null);
        TextDisplay sign = sign(a);
        check("hologram appears above the dock", sign != null && main(() -> sign.getLocation().getY() - getServer().getPlayerExact(a.name).getY()) > 2);
        int id = sign.getEntityId();
        check("client sees the hologram", await(1000, () -> a.entities.containsKey(id) && a.displays.getOrDefault(id, "").contains("Bok, Tester!")));
        console("vf admin give Tester crowns 1234");
        check("hologram follows the balance", await(2000, () -> a.displays.get(id).contains("Krune » 1.234")));
        main(() -> getServer().getPlayerExact(a.name).teleport(new Location(world, 0.5, 100, -60)));
        check("hologram is gone far from the dock", await(2000, () -> sign(a) == null && !a.entities.containsKey(id)));
        home(a);
        check("hologram comes back near the dock", await(2000, () -> sign(a) != null));
    }

    private void rod(Bot a) {
        menu(a, 10);
        check("rod menu opens: " + a.title, a.title != null);
        a.click(13);
        check("rod is given", await(2000, () -> main(() -> vf.rods().hasValid(getServer().getPlayerExact(a.name)))));
        a.click(13);
        sleep(150);
        check("second click gives no second rod", main(() -> Arrays.stream(getServer().getPlayerExact(a.name).getInventory().getContents())
                .filter(i -> i != null && i.getType() == Material.FISHING_ROD).count()) == 1);
        shut(a);
        a.hold(0);
        a.command("vf admin island create Test 50");
        await(2000, () -> main(() -> vf.islands().get("test")) != null);
        a.command("vf admin dock set test");
        check("dock is set by command", await(2000, () -> main(() -> vf.islands().get("test")).dock != null));
    }

    private void fishing(Bot a) {
        PlayerData d = data(a);
        check("hook stops in the void", castAndWait(a, "WAITING"));
        sleep(250);
        var hook = a.entities.values().stream().filter(e -> e.getType() == net.minecraft.world.entity.EntityTypes.FISHING_BOBBER).findFirst();
        var anchor = a.entities.values().stream().filter(e -> e.getType() == net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY && e.getY() < 100).findFirst();
        check("client sees hook and marker", hook.isPresent() && anchor.isPresent());
        check("marker is 10 blocks below the dock: " + anchor.map(e -> e.getY()), anchor.isPresent() && Math.abs(anchor.get().getY() - 90) < 1.5);
        check("client is told what the hook is attached to", hook.isPresent() && anchor.isPresent()
                && a.entityData.getOrDefault(hook.get().getId(), "").contains("value=" + (anchor.get().getId() + 1)));
        check("server keeps the hook at the marker", main(() -> {
            FishHook h = getServer().getPlayerExact(a.name).getFishHook();
            return h != null && Math.abs(h.getY() - anchor.get().getY()) < 1.5;
        }));
        check("bite comes", await(3000, () -> phase(a).equals("BITE")));
        sleep(600);
        a.use(YAW, PITCH);
        check("precise catch is booked", await(1000, () -> d.stat("catches") == 1 && d.stat("precise") == 1));
        sleep(150);
        check("nothing left behind", leftovers().isEmpty());
        check("reward is shown: " + a.bars.getLast(), !a.bars.isEmpty());
        check("particles reach the client: " + a.particles, a.particles > 0);

        castAndWait(a, "WAITING");
        a.use(YAW, PITCH);
        sleep(150);
        check("too early pays nothing", d.stat("catches") == 1 && phase(a).equals("NONE"));
        castAndWait(a, "BITE");
        check("too late pays nothing", await(4500, () -> phase(a).equals("NONE")) && d.stat("catches") == 1);

        castAndWait(a, "WAITING");
        a.hold(5);
        check("changing the held item ends the cast", await(1000, () -> phase(a).equals("NONE")));
        a.hold(0);
        castAndWait(a, "WAITING");
        home(a);
        check("teleport ends the cast", phase(a).equals("NONE"));
        // An ordinary rod keeps its vanilla behaviour.
        main(() -> { getServer().getPlayerExact(a.name).getInventory().setItem(1, new ItemStack(Material.FISHING_ROD)); return null; });
        a.hold(1);
        a.use(YAW, PITCH);
        sleep(1500);
        check("ordinary rod is ignored", phase(a).equals("NONE") && main(() -> getServer().getPlayerExact(a.name).getFishHook() != null));
        a.use(YAW, PITCH);
        sleep(200);
        a.hold(0);
        main(() -> { getServer().getPlayerExact(a.name).getInventory().setItem(1, null); return null; });
    }

    private void enchants(Bot a) {
        PlayerData d = data(a);
        console("vf admin give Tester crowns 1000");
        console("vf admin give Tester shards 100");
        long crowns = d.crowns, shards = d.shards;
        menu(a, 12);
        check("12 enchants are listed", main(() -> Arrays.stream(new int[] {10, 11, 12, 13, 14, 15, 19, 20, 21, 22, 23, 24}).allMatch(s -> !plain(a.window.get(s)).isBlank())));
        a.click(11);
        sleep(250);
        check("locked enchant cannot be opened", plain(a.window.get(16)).equals("Stanje"));
        int before = a.windowId;
        a.click(10);
        await(2000, () -> a.windowId != before);
        sleep(80);
        a.click(11);
        a.click(11);
        sleep(300);
        check("double click buys one level", d.level(EnchantId.COIN_MAGNET) == 1 && crowns - d.crowns == 150 && shards - d.shards == 18);
        shut(a);
        check("rod lists the enchant", main(() -> getServer().getPlayerExact(a.name).getInventory().getItem(0).lore().toString().contains("Magnet")));

        console("vf admin enchant Tester appraiser 3");
        int lost = 0, won = 0;
        for (int i = 0; i < 6 && (lost == 0 || won == 0); i++) {
            castAndWait(a, "BITE");
            a.swapHands();
            sleep(150);
            if (phase(a).equals("NONE")) lost++;
            else if (await(3000, () -> phase(a).equals("BITE"))) {
                long catches = d.stat("catches");
                a.use(YAW, PITCH);
                if (await(500, () -> d.stat("catches") == catches + 1)) won++;
            }
        }
        check("going deeper: won " + won + ", lost " + lost, won + lost > 0);
        check("rod stayed in the main hand", main(() -> getServer().getPlayerExact(a.name).getInventory().getItem(0)) != null);
        console("vf admin enchant Tester appraiser 0");
    }

    private Puzzle hookChallenge(Bot a, EnchantId id, int level) {
        console("vf admin enchant " + a.name + " " + id.id + " " + level);
        console("vf admin catch " + a.name + " " + id.id);
        if (!castAndWait(a, "BITE")) throw new IllegalStateException("no bite for " + id);
        a.use(YAW, PITCH);
        if (!await(2000, () -> a.title != null)) throw new IllegalStateException("no window for " + id);
        sleep(150);
        return main(() -> vf.menus().current(getServer().getPlayerExact(a.name)) instanceof ChallengeMenu m ? m.puzzle() : null);
    }

    private void challenge(Bot a, EnchantId id) {
        PlayerData d = data(a);
        Puzzle p = hookChallenge(a, id, 3);
        check(id.id + " opens as \"" + a.title + "\" with goal \"" + plain(a.window.get(4)) + "\"", p != null && p.type == id);
        check(id.id + " fills the window", java.util.stream.IntStream.range(0, 54).allMatch(i -> a.window.containsKey(i) && !a.window.get(i).isEmpty()));
        long worth = d.crowns + d.shards + d.storage.values().stream().mapToInt(i -> i).sum();
        solve(a, p);
        check(id.id + " is solved by clicks and closes", await(3000, () -> a.title == null) && p.isSuccess());
        check(id.id + " says: " + a.chat.getLast(), true);
        if (id == EnchantId.TREASURE_MAP) treasure(a);
        long now = d.crowns + d.shards + d.storage.values().stream().mapToInt(i -> i).sum();
        check(id.id + " pays " + (now - worth), now > worth);
        console("vf admin enchant " + a.name + " " + id.id + " 0");
    }

    private void solve(Bot a, Puzzle p) {
        switch (p) {
            case SafePuzzle s -> {
                int[] value = (int[]) field(s, "value"), target = (int[]) field(s, "target");
                for (int i = 0; i < 3; i++) for (int n = 0; n < 9 && value[i] != target[i]; n++) press(a, 29 + 2 * i, 0);
            }
            case RelicPuzzle r -> {
                int[] turn = (int[]) field(r, "turn"), target = (int[]) field(r, "target");
                for (int i = 0; i < 4; i++) for (int n = 0; n < 4 && turn[i] != target[i]; n++) press(a, 28 + 2 * i, 1);
            }
            case KeyPuzzle k -> {
                int[] profile = (int[]) field(k, "profile");
                List<?> parts = (List<?>) field(k, "parts");
                Set<Integer> used = new HashSet<>();
                for (int height : profile) for (int i = 0; i < parts.size(); i++) if (parts.get(i).equals(height) && used.add(i)) {
                    press(a, 36 + i, 0);
                    break;
                }
            }
            case CapsulePuzzle c -> {
                int[] sequence = (int[]) field(c, "sequence");
                await(9000, () -> plain(a.window.get(37)).length() > 0 && !a.window.get(37).toString().contains("glass_pane"));
                for (int symbol : sequence) press(a, 37 + symbol, 0);
            }
            case OverchargePuzzle o -> {
                await(9000, () -> o.pulses() >= 2);
                press(a, 40, 0);
            }
            case CranePuzzle c -> {
                int first = (int) field(c, "hook");
                check("wind moves the crane by itself", await(9000, () -> (int) field(c, "hook") != first));
                for (int n = 0; n < 9 && (int) field(c, "hook") % 3 != 1; n++) press(a, 51, 0);
                press(a, 49, 0);
            }
            case PipePuzzle q -> pipes(a, q);
            default -> throw new IllegalStateException();
        }
    }

    private void press(Bot a, int slot, int button) {
        a.click(slot, button, ContainerInput.PICKUP);
        sleep(60);
    }

    /** Finds the rotations on a copy of the board, then clicks them. */
    private void pipes(Bot a, PipePuzzle p) {
        int[] mask = (int[]) field(p, "mask"), sinks = (int[]) field(p, "sinkRows");
        int size = (int) field(p, "size"), source = (int) field(p, "sourceRow"), blocked = (int) field(p, "blocked");
        int[] turns = new int[mask.length], copy = mask.clone();
        while (!connected(copy, size, source, sinks)) {
            int i = 0;
            while (true) {
                if (i != blocked) {
                    copy[i] = (copy[i] << 1 | copy[i] >> 3) & 15;
                    turns[i] = (turns[i] + 1) % 4;
                    if (turns[i] != 0) break;
                }
                i++;
            }
        }
        for (int i = 0; i < turns.length; i++) for (int n = 0; n < turns[i] && !p.isDone(); n++) press(a, p.slot(i), 0);
    }

    private static boolean connected(int[] m, int n, int source, int[] sinks) {
        if ((m[source * n] & 8) == 0) return false;
        Set<Integer> on = new HashSet<>(Set.of(source * n));
        Deque<Integer> open = new ArrayDeque<>(on);
        int[] dx = {0, 1, 0, -1}, dy = {-1, 0, 1, 0};
        while (!open.isEmpty()) {
            int at = open.poll();
            for (int k = 0; k < 4; k++) {
                int x = at % n + dx[k], y = at / n + dy[k];
                if ((m[at] & 1 << k) == 0 || x < 0 || y < 0 || x >= n || y >= n || (m[y * n + x] & 1 << (k + 2) % 4) == 0) continue;
                if (on.add(y * n + x)) open.add(y * n + x);
            }
        }
        return Arrays.stream(sinks).allMatch(r -> on.contains(r * n + n - 1) && (m[r * n + n - 1] & 2) != 0);
    }

    /** Aims at the X with the vanilla bobber physics: gravity 0.03, drag 0.92. */
    private void treasure(Bot a) {
        PlayerData d = data(a);
        TextDisplay mark = (TextDisplay) leftovers().stream().filter(e -> e instanceof TextDisplay).findFirst().orElse(null);
        check("treasure X is placed", mark != null);
        if (mark == null) return;
        check("client sees the X", await(1000, () -> a.entities.values().stream().anyMatch(e -> e.getUUID().equals(mark.getUniqueId()))));
        Location x = main(mark::getLocation);
        double dx = x.getX() - 0.5, dz = x.getZ() - 2.5, want = Math.hypot(dx, dz), best = 99;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = 0;
        for (float t = -60; t < 80; t += 0.5f) {
            double r = Math.toRadians(t), h = Math.cos(r), v = Math.clamp(-Math.tan(r), -5, 5) * 1.0;
            double len = Math.hypot(1, v), scale = 0.6 / len + 0.5, vx = scale, vy = v * scale, px = 0.3, py = 101.62;
            while (py > x.getY()) {
                vy -= 0.03;
                px += vx;
                py += vy;
                vx *= 0.92;
                vy *= 0.92;
            }
            if (Math.abs(px - want) < best) {
                best = Math.abs(px - want);
                pitch = t;
            }
        }
        for (int i = 0; i < 4 && d.stat("treasures") == 0; i++) {
            sleep(450);
            a.use(yaw, pitch);
            if (!await(5000, () -> phase(a).equals("BITE"))) continue;
            a.use(yaw, pitch);
            sleep(300);
            if (d.stat("treasures") == 0) System.out.println("LIVETEST aim missed: " + a.chat.getLast());
        }
        check("treasure is reeled in: " + a.chat.getLast(), d.stat("treasures") == 1);
    }

    private Bot endings(Bot a) throws Exception {
        PlayerData d = data(a);
        Puzzle p = hookChallenge(a, EnchantId.SAFECRACKER, 3);
        int[] value = (int[]) field(p, "value"), target = (int[]) field(p, "target");
        while (value[0] != target[0]) press(a, 29, 0);
        long crowns = d.crowns;
        shut(a);
        check("closing the safe pays the open third", d.crowns - crowns == 90);

        p = hookChallenge(a, EnchantId.KEYSMITH, 3);
        a.quit();
        await(3000, () -> player(a) == null);
        check("quitting ends the challenge", p.isDone());
        Bot b = join("Tester");
        check("progress survives a rejoin", data(b) != null && data(b) != d && data(b).crowns == d.crowns && data(b).stat("catches") == d.stat("catches"));
        castAndWait(b, "WAITING");
        b.quit();
        await(3000, () -> player(b) == null);
        sleep(150);
        check("quitting while fishing leaves nothing", leftovers().isEmpty());
        return join("Tester");
    }

    private String inventory(Bot a) {
        return main(() -> Arrays.toString(getServer().getPlayerExact(a.name).getInventory().getContents()) + getServer().getPlayerExact(a.name).getItemOnCursor());
    }

    private void theft(Bot a) {
        main(() -> { getServer().getPlayerExact(a.name).getInventory().setItem(9, new ItemStack(Material.DIAMOND, 5)); return null; });
        String before = inventory(a);
        menu(a);
        int top = 36;
        a.click(4, 0, ContainerInput.QUICK_MOVE);
        a.click(4, 3, ContainerInput.SWAP);
        a.click(4, 40, ContainerInput.SWAP);
        a.click(4, 1, ContainerInput.THROW);
        a.click(4, 0, ContainerInput.PICKUP_ALL);
        a.click(4, 2, ContainerInput.CLONE);
        a.click(top, 0, ContainerInput.QUICK_MOVE);
        a.click(top, 0, ContainerInput.PICKUP);
        a.click(-999, 0, ContainerInput.QUICK_CRAFT);
        a.click(0, 1, ContainerInput.QUICK_CRAFT);
        a.click(-999, 2, ContainerInput.QUICK_CRAFT);
        sleep(300);
        shut(a);
        check("no click moves an item into or out of a menu", inventory(a).equals(before));
        check("nothing was dropped", main(() -> world.getEntitiesByClass(Item.class).isEmpty()));
    }

    private void sell(Bot a) {
        PlayerData d = data(a);
        main(() -> { d.storage.clear(); return null; });
        console("vf admin give Tester scrap_plate 10");
        console("vf admin give Tester void_amber 2");
        long crowns = d.crowns;
        menu(a, 14);
        a.click(9, 1, ContainerInput.PICKUP);
        sleep(150);
        a.click(49);
        a.click(49);
        sleep(300);
        check("sell all skips kept items and pays once", d.count("scrap_plate") == 10 && d.count("void_amber") == 0 && d.crowns - crowns == 36);
        shut(a);
        check("sale message: " + a.chat.getLast(), true);
    }

    private void winch(Bot a) {
        PlayerData d = data(a);
        for (String what : List.of("crowns 40000", "scrap_plate 300", "copper_gear 200", "void_rope 200", "motor_part 3", "industrial_motor 1")) console("vf admin give Tester " + what);
        IslandData island = main(() -> vf.islands().get("test"));
        menu(a, 16);
        for (int slot : new int[] {11, 13, 15}) {
            a.click(slot);
            sleep(200);
        }
        check("three parts start the winch", island.winchTier == 1 && d.count("motor_part") == 0);
        check("winch produces", await(9000, () -> island.treasuryCrowns() >= 1));
        long crowns = d.crowns;
        a.click(12);
        sleep(200);
        check("treasury is collected", d.crowns > crowns);
        a.click(14);
        sleep(200);
        check("winch upgrade", island.winchTier == 2 && d.count("industrial_motor") == 0);
        shut(a);
    }

    private void settings(Bot a) {
        menu(a, 23);
        String before = a.title;
        a.click(11);
        check("language changes the window: " + before + " -> ", await(1500, () -> a.title != null && !a.title.equals(before)));
        sleep(100);
        a.click(13);
        a.click(15);
        sleep(200);
        PlayerData d = data(a);
        check("settings are kept", d.lang.equals("en") && d.particles.equals("reduced") && !d.sounds);
        shut(a);
        menu(a, 21);
        check("collection opens: " + a.title, a.title != null);
        shut(a);
        a.command("vf lang hr");
        sleep(200);
        check("language command", d.lang.equals("hr"));
    }

    private void visitors(Bot a) throws Exception {
        Bot v = join("Visitor");
        menu(v, 10);
        v.click(13);
        sleep(200);
        shut(v);
        v.hold(0);
        sleep(450);
        v.use(YAW, PITCH);
        await(4000, () -> v.chat.stream().anyMatch(c -> c.contains(text("msg.not-your-dock"))));
        check("stranger cannot use a private dock: " + v.chat.getLast(), phase(v).equals("NONE") && v.chat.stream().anyMatch(c -> c.contains(text("msg.not-your-dock"))));
        console("vf admin dock public test true");
        check("public dock works for a visitor", castAndWait(v, "WAITING"));
        main(() -> { getServer().getPlayerExact("Visitor").setHealth(0); return null; });
        sleep(200);
        check("death ends the cast", phase(v).equals("NONE"));
        main(() -> {
            Player owner = getServer().getPlayerExact("Tester");
            getServer().getPlayerExact("Visitor").spigot().respawn();
            getServer().getPlayerExact("Visitor").getInventory().setItem(0, owner.getInventory().getItem(0).clone());
            world.getEntitiesByClass(Item.class).forEach(Entity::remove);
            return null;
        });
        home(v);
        sleep(450);
        v.use(YAW, PITCH);
        sleep(300);
        check("someone else's rod is refused: " + v.chat.getLast(), phase(v).equals("NONE") && main(() -> getServer().getPlayerExact("Visitor").getFishHook() == null)
                && v.chat.getLast().contains(text("msg.rod-foreign")));
        // A copy of the owner's rod dies as soon as a replacement is issued.
        main(() -> {
            Player owner = getServer().getPlayerExact("Tester");
            ItemStack copy = owner.getInventory().getItem(0).clone();
            owner.getInventory().setItem(0, null);
            vf.rods().give(owner, vf.players().get(owner));
            owner.getInventory().setItem(3, copy);
            return null;
        });
        a.hold(3);
        sleep(450);
        a.use(YAW, PITCH);
        sleep(300);
        check("old copy is removed: " + a.chat.getLast(), main(() -> getServer().getPlayerExact("Tester").getInventory().getItem(3)) == null);
        a.hold(0);
        // Two players at once.
        main(() -> { Player p = getServer().getPlayerExact("Visitor"); p.getInventory().clear(); vf.rods().give(p, vf.players().get(p)); return null; });
        sleep(450);
        a.use(YAW, PITCH);
        v.use(YAW, PITCH);
        check("two players fish at once", await(5000, () -> phase(a).equals("BITE")) & await(5000, () -> phase(v).equals("BITE")));
        TextDisplay theirs = sign(v);
        check("everyone sees only their own hologram", theirs != null && !theirs.equals(sign(a)) && v.displays.get(theirs.getEntityId()).contains("Bok, Visitor!")
                && !a.entities.containsKey(theirs.getEntityId()) && !v.entities.containsKey(sign(a).getEntityId()));
        v.quit();
        check("hologram leaves with its player", await(3000, () -> !main(theirs::isValid)));
        await(6000, () -> phase(a).equals("NONE"));
    }

    private void visuals(Bot a) {
        String vanilla = main(() -> getServer().getPlayerExact("Tester").getInventory().getItem(0).getItemMeta().toString());
        check("rod has no custom model without the pack", !vanilla.contains("omness_void_rod"));
        main(() -> {
            vf.getConfig().set("resource-pack.url", "http://127.0.0.1:1/pack.zip");
            vf.getConfig().set("resource-pack.sha1", "a".repeat(40));
            vf.getConfig().set("hologram.enabled", false);
            return null;
        });
        console("vf admin visuals full");
        check("pack is offered and optional", await(2000, () -> a.pack != null) && !a.pack.required());
        check("hologram can be switched off", await(2000, () -> sign(a) == null));
        main(() -> { vf.getConfig().set("hologram.enabled", true); return null; });
        a.packLoaded();
        sleep(300);
        check("rod uses the pack after loading", main(() -> getServer().getPlayerExact("Tester").getInventory().getItem(0).getItemMeta().toString()).contains("omness_void_rod"));
        menu(a, 12);
        check("menu icons use the pack", a.window.get(10).getComponents().toString().contains("omnessvoidfishing:enchant"));
        shut(a);
        PlayerData d = data(a);
        long catches = d.stat("catches");
        castAndWait(a, "BITE");
        sleep(300);
        check("rod shows the taut pose and keeps the hook", phase(a).equals("BITE")
                && main(() -> getServer().getPlayerExact("Tester").getInventory().getItem(0).getItemMeta().toString()).contains("taut"));
        a.use(YAW, PITCH);
        check("catch works with animations", await(1000, () -> d.stat("catches") == catches + 1));
        console("vf admin visuals vanilla");
        check("hologram can be switched on", await(2000, () -> sign(a) != null));
        check("vanilla look comes back", !main(() -> getServer().getPlayerExact("Tester").getInventory().getItem(0).getItemMeta().toString()).contains("omness_void_rod"));
    }

    private void persistence(Bot a) throws Exception {
        PlayerData d = data(a);
        var config = vf.getDataFolder().toPath().resolve("config.yml");
        String good = java.nio.file.Files.readString(config);
        String broken = good.replace("language:", "language: [");
        var before = vf.settings();
        java.nio.file.Files.writeString(config, broken);
        console("vf admin reload");
        check("a broken config.yml changes nothing and is not overwritten", vf.settings() == before && vf.getConfig().contains("storage.type", true)
                && java.nio.file.Files.readString(config).equals(broken));
        java.nio.file.Files.writeString(config, good);
        console("vf admin migrate sqlite");
        check("data moves to SQLite", await(5000, () -> vf.store().type().equals("sqlite")));
        console("vf admin give Tester crowns 7");
        console("vf admin backup");
        console("vf admin reload");
        a.quit();
        await(3000, () -> player(a) == null);
        Bot b = join("Tester");
        check("rejoin after migration keeps everything", data(b).crowns == d.crowns && data(b).storage.equals(d.storage) && data(b).enchants.equals(d.enchants));
        check("rod still works after a rejoin", main(() -> vf.rods().holds(getServer().getPlayerExact("Tester"))));
        check("fishing works on SQLite", castAndWait(b, "WAITING"));
    }
}
