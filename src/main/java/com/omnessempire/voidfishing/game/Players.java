package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Loaded player data. Loading and saving never block the main thread. */
public final class Players implements Listener {
    private final VoidFishingPlugin plugin;
    private final Map<UUID, PlayerData> loaded = new HashMap<>();
    private final Set<UUID> dirty = new HashSet<>();
    /** Players whose stored data is unreadable. They get no wallet at all rather than an empty one. */
    private final Set<UUID> damaged = new HashSet<>();

    public Players(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    /** Null while loading or when the stored data is damaged. */
    public PlayerData get(Player player) {
        return loaded.get(player.getUniqueId());
    }

    public Collection<PlayerData> all() {
        return loaded.values();
    }

    /** Like get, but tells the player why nothing can happen yet. */
    public PlayerData require(Player player) {
        PlayerData data = get(player);
        if (data == null) plugin.messages().chat(player, damaged.contains(player.getUniqueId()) ? "msg.data-damaged" : "msg.data-loading");
        return data;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        load(event.getPlayer());
    }

    public void load(Player player) {
        UUID id = player.getUniqueId();
        plugin.store().loadPlayer(id).whenComplete((data, error) -> plugin.sync(() -> {
            if (!player.isOnline() || loaded.containsKey(id)) return;
            if (error != null) {
                damaged.add(id);
                plugin.getLogger().log(Level.SEVERE, "Data of " + player.getName() + " (" + id + ") was not loaded and stays untouched", error);
                plugin.messages().chat(player, "msg.data-damaged");
                return;
            }
            damaged.remove(id);
            PlayerData ready = data != null ? data : new PlayerData(id, player.getName());
            ready.name = player.getName();
            if (ready.lang.isEmpty()) ready.lang = plugin.settings().language();
            loaded.put(id, ready);
            plugin.visuals().onDataReady(player);
        }));
    }

    /** Runs after the fishing and menu listeners have settled whatever was in progress. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        PlayerData data = loaded.remove(id);
        damaged.remove(id);
        dirty.remove(id);
        if (data != null) plugin.store().commit(List.of(data), List.of());
    }

    /** For frequent small changes such as an ordinary catch; written with the next autosave. */
    public void touch(PlayerData data) {
        dirty.add(data.uuid);
    }

    /** For purchases, sales and rare rewards; queued for writing immediately. */
    public void save(PlayerData data) {
        dirty.remove(data.uuid);
        plugin.store().commit(List.of(data), List.of());
    }

    /** Saves both sides of a transaction as one change. */
    public void save(PlayerData data, IslandData island) {
        dirty.remove(data.uuid);
        plugin.store().commit(List.of(data), List.of(island));
    }

    public void saveDirty() {
        List<PlayerData> changed = loaded.values().stream().filter(p -> dirty.contains(p.uuid)).toList();
        dirty.clear();
        changed.forEach(p -> plugin.store().commit(List.of(p), List.of()));
    }

    public void saveAll() {
        dirty.addAll(loaded.keySet());
        saveDirty();
    }
}
