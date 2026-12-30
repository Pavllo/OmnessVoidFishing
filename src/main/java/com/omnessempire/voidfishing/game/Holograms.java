package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

/** The hologram above a dock. A nearby player sees only their own copy, in their language and with their numbers. */
public final class Holograms implements Listener {
    private static final double RANGE = 32;
    /** Dark enough that the text stays readable in front of a bright sky. */
    private static final Color BACKGROUND = Color.fromARGB(0xC0000000);

    /** The values behind the text: rendering it again every time would cost far more than comparing them. */
    private record Shown(TextDisplay display, Location at, List<Object> values) {}

    private final VoidFishingPlugin plugin;
    private final Map<UUID, Shown> shown = new HashMap<>();

    public Holograms(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    /** What this player sees now, or null. For integration tests on a live server. */
    public TextDisplay of(Player player) {
        Shown now = shown.get(player.getUniqueId());
        return now == null ? null : now.display;
    }

    public void tick() {
        List<IslandData> docks = !plugin.settings().hologram() ? List.of() : plugin.islands().all().stream().filter(i -> i.dock != null).toList();
        plugin.getServer().getOnlinePlayers().forEach(player -> update(player, docks));
    }

    private void update(Player player, List<IslandData> docks) {
        UUID id = player.getUniqueId();
        PlayerData data = plugin.players().get(player);
        Location at = data == null ? null : nearest(player, docks);
        Shown now = shown.get(id);
        if (now != null && (!now.at.equals(at) || !now.display.isValid())) {
            remove(id);
            now = null;
        }
        if (at == null) return;
        Voice voice = plugin.messages().voice(player);
        List<Object> values = List.of(voice, data.crowns, data.shards, data.stat("catches"));
        if (now != null && now.values.equals(values)) return;
        TextDisplay display = now == null ? spawn(player, at) : now.display;
        display.text(Component.join(JoinConfiguration.newlines(), voice.lore("hologram",
                Map.of("player", player.getName(), "crowns", data.crowns, "shards", data.shards, "catches", data.stat("catches")))));
        shown.put(id, new Shown(display, at, values));
    }

    private Location nearest(Player player, List<IslandData> docks) {
        String world = player.getWorld().getName();
        Vector from = player.getLocation().toVector();
        Vector best = null;
        double distance = RANGE * RANGE;
        for (IslandData island : docks) {
            if (!island.world.equals(world)) continue;
            Vector at = new Vector(island.dock[0], island.dock[1] + plugin.settings().hologramHeight(), island.dock[2]);
            double d = from.distanceSquared(at);
            if (d < distance) {
                distance = d;
                best = at;
            }
        }
        return best == null ? null : best.toLocation(player.getWorld());
    }

    private TextDisplay spawn(Player player, Location at) {
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            player.showEntity(plugin, d);
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setBackgroundColor(BACKGROUND);
            d.setShadowed(true);
            d.setLineWidth(400);
        });
    }

    private void remove(UUID player) {
        Shown now = shown.remove(player);
        if (now != null) now.display.remove();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        List.copyOf(shown.keySet()).forEach(this::remove);
    }
}
