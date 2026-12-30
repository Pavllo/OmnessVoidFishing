package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.Settings;
import com.omnessempire.voidfishing.VoidFishingPlugin;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

/** Offers the optional pack and remembers who really loaded it. Everyone else keeps the vanilla look. */
public final class Visuals implements Listener {
    public enum Pack { NONE, PENDING, LOADED, DECLINED, FAILED }

    private final VoidFishingPlugin plugin;
    private final Map<UUID, Pack> packs = new HashMap<>();
    /** Pack that was offered last, so it can be removed after the configuration changes. */
    private UUID offered;

    public Visuals(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    public Pack status(Player player) {
        return packs.getOrDefault(player.getUniqueId(), Pack.NONE);
    }

    public boolean textures(Player player) {
        return plugin.settings().textures() && status(player) == Pack.LOADED;
    }

    public boolean animations(Player player) {
        return plugin.settings().animations() && status(player) == Pack.LOADED;
    }

    public void onDataReady(Player player) {
        offer(player);
        plugin.rods().refresh(player);
    }

    private static UUID packId(Settings settings) {
        return UUID.nameUUIDFromBytes(("omnessvoidfishing:" + settings.packSha1()).getBytes(StandardCharsets.UTF_8));
    }

    private void offer(Player player) {
        Settings settings = plugin.settings();
        if (!settings.needsPack() || settings.packProblem() != null) return;
        if (settings.packIncluded()) {
            // Sent by the server itself, possibly before the player joined the world.
            if (player.hasResourcePack()) packs.put(player.getUniqueId(), Pack.LOADED);
            return;
        }
        offered = packId(settings);
        packs.put(player.getUniqueId(), Pack.PENDING);
        player.addResourcePack(offered, settings.packUrl(), HexFormat.of().parseHex(settings.packSha1()),
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection()
                        .serialize(plugin.messages().voice(player).text("pack.prompt")), false);
    }

    /** Applies changed settings to everyone online. */
    public void apply() {
        UUID previous = offered;
        boolean same = previous != null && plugin.settings().needsPack() && plugin.settings().packProblem() == null
                && !plugin.settings().packIncluded() && previous.equals(packId(plugin.settings()));
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!same || status(player) != Pack.LOADED) {
                packs.remove(player.getUniqueId());
                if (previous != null && !same) player.removeResourcePack(previous);
                offer(player);
            }
            plugin.rods().refresh(player);
        }
        if (!same && !plugin.settings().needsPack()) offered = null;
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        Settings settings = plugin.settings();
        if (!settings.needsPack()) return;
        if (!settings.packIncluded() && !event.getID().equals(offered)) return;
        Player player = event.getPlayer();
        Pack next = switch (event.getStatus()) {
            case SUCCESSFULLY_LOADED -> Pack.LOADED;
            case ACCEPTED, DOWNLOADED -> Pack.PENDING;
            case DECLINED -> Pack.DECLINED;
            case DISCARDED -> Pack.NONE;
            default -> Pack.FAILED;
        };
        // With a merged server pack, an unrelated extra pack failing says nothing about ours.
        if (settings.packIncluded() && next != Pack.LOADED && status(player) == Pack.LOADED && event.getStatus() != PlayerResourcePackStatusEvent.Status.DISCARDED) return;
        Pack before = packs.put(player.getUniqueId(), next);
        if (before == next) return;
        if (next == Pack.LOADED) plugin.messages().chat(player, "pack.loaded");
        if (next == Pack.DECLINED || next == Pack.FAILED) plugin.messages().chat(player, "pack.vanilla");
        plugin.rods().refresh(player);
        plugin.menus().redraw(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        packs.remove(event.getPlayer().getUniqueId());
    }
}
