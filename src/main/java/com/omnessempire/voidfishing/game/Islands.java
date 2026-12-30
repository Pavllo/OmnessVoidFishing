package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.IslandData;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Standalone islands defined by administrators, plus winch production. */
public final class Islands implements IslandProvider {
    private final VoidFishingPlugin plugin;
    private final TreeMap<String, IslandData> islands = new TreeMap<>();
    private final Set<String> dirty = new HashSet<>();
    private long lastProduction;

    public Islands(VoidFishingPlugin plugin) {
        this.plugin = plugin;
        plugin.store().loadIslands().forEach(i -> islands.put(i.id, i));
        lastProduction = plugin.now();
    }

    public IslandData get(String id) {
        return islands.get(id);
    }

    public void add(IslandData island) {
        islands.put(island.id, island);
        save(island);
    }

    public void remove(IslandData island) {
        islands.remove(island.id);
        dirty.remove(island.id);
        plugin.store().deleteIsland(island.id);
    }

    public void save(IslandData island) {
        dirty.remove(island.id);
        plugin.store().commit(List.of(), List.of(island));
    }

    @Override
    public List<IslandData> all() {
        return List.copyOf(islands.values());
    }

    @Override
    public IslandData fishingAt(Location hook) {
        String world = hook.getWorld().getName();
        for (IslandData island : islands.values()) {
            if (island.dock != null && island.fishingArea != null && island.world.equals(world)
                    && island.fishingArea.containsColumn(hook.getX(), hook.getZ())) return island;
        }
        return null;
    }

    @Override
    public IslandData ofMember(UUID player, Location at) {
        IslandData first = null;
        for (IslandData island : islands.values()) {
            if (!island.isMember(player)) continue;
            if (isInside(island, at)) return island;
            if (first == null) first = island;
        }
        return first;
    }

    private static boolean isInside(IslandData island, Location at) {
        return island.world.equals(at.getWorld().getName()) && island.region.contains(at.getX(), at.getY(), at.getZ());
    }

    public int present(IslandData island) {
        return (int) plugin.getServer().getOnlinePlayers().stream().filter(p -> isPresent(island, p)).count();
    }

    private static boolean isPresent(IslandData island, Player player) {
        return island.isMember(player.getUniqueId()) && isInside(island, player.getLocation());
    }

    /** Called once a second. Only time since the previous call counts, so downtime and lag spikes pay nothing extra. */
    public void produce() {
        long now = plugin.now();
        long elapsed = Math.clamp(now - lastProduction, 0, 2000);
        lastProduction = now;
        for (IslandData island : islands.values()) {
            if (island.winchTier > 0 && plugin.economy().produce(island, elapsed, present(island) > 0)) dirty.add(island.id);
        }
    }

    public void saveDirty() {
        List<IslandData> changed = islands.values().stream().filter(i -> dirty.contains(i.id)).toList();
        dirty.clear();
        changed.forEach(i -> plugin.store().commit(List.of(), List.of(i)));
    }
}
