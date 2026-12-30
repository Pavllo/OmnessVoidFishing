package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

final class WinchMenu extends Menu {
    private static final Map<String, Material> PART_ICONS = new LinkedHashMap<>();

    static {
        PART_ICONS.put("frame", Material.IRON_BARS);
        PART_ICONS.put("reel", Material.LEAD);
        PART_ICONS.put("motor", Material.PISTON);
    }

    private final IslandData island;

    WinchMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 5);
        this.island = plugin.islands().ofMember(player.getUniqueId(), player.getLocation());
    }

    @Override
    protected Component title() {
        return voice().text("gui.winch.title");
    }

    @Override
    protected void tick(int tick) {
        if (tick % 20 == 0 && island != null && island.winchTier > 0) redraw();
    }

    @Override
    protected void draw() {
        back(36, new MainMenu(plugin, player, data));
        tasks();
        if (island == null) {
            set(4, icon(Material.BARRIER, "winch.no-island", Map.of()));
            fill();
            return;
        }
        Voice voice = voice();
        int present = plugin.islands().present(island);
        if (island.winchTier == 0) {
            set(4, icon(Material.CRAFTING_TABLE, "winch.build", Map.of("island", island.id, "done", island.winchParts.size(), "total", plugin.balance().parts.size(),
                    "rate", voice.crowns(plugin.balance().tiers.getFirst().crownsPerHour()))));
            int slot = 11;
            for (Balance.Part part : plugin.balance().parts.values()) {
                part(slot, part);
                slot += 2;
            }
        } else {
            long rate = plugin.economy().ratePerHour(island);
            set(4, icon(Material.PISTON, present > 0 ? "winch.running" : "winch.stopped", Map.of("island", island.id, "level", voice.styled("num", Voice.roman(island.winchTier)),
                    "rate", voice.crowns(rate), "present", present)));
            set(12, icon(Material.CHEST, "winch.treasury", Map.of("amount", voice.crowns(island.treasuryCrowns()))), c -> collect());
            upgrade(voice);
        }
        fill();
    }

    private List<Component> requirements(long crowns, Map<String, Integer> items) {
        Voice voice = voice();
        List<Component> lines = new ArrayList<>();
        items.forEach((id, need) -> lines.add(requirement(voice.item(id), data.count(id), need)));
        if (crowns > 0) lines.add(requirement(voice.styled("crowns", voice.raw("currency.crowns.name")), data.crowns, crowns));
        return lines;
    }

    private Component requirement(Component what, long have, long need) {
        return voice().text(have >= need ? "gui.winch.met" : "gui.winch.unmet", Map.of("what", what, "done", Math.min(have, need), "total", need));
    }

    private void part(int slot, Balance.Part part) {
        Voice voice = voice();
        Component name = voice.styled("item", voice.raw("winch.parts." + part.id()));
        if (island.winchParts.contains(part.id())) {
            set(slot, icon(Material.LIME_STAINED_GLASS, name, voice.lore("gui.winch.installed", Map.of())));
            return;
        }
        List<Component> lore = new ArrayList<>(requirements(part.crowns(), part.items()));
        lore.addAll(voice.lore("gui.winch.install", Map.of()));
        set(slot, icon(PART_ICONS.get(part.id()), name, lore), c -> {
            Economy.Result result = plugin.economy().installPart(data, island, part.id());
            if (!result.ok()) {
                Failures.tell(plugin, player, result);
            } else {
                plugin.players().save(data, island);
                plugin.messages().chat(player, "msg.part-installed", Map.of("part", name,
                        "cost", voice.costs(result.crowns(), 0, result.items()), "done", island.winchParts.size(), "total", plugin.balance().parts.size()));
                if (island.winchTier > 0) plugin.messages().chat(player, "msg.winch-started", Map.of("rate", voice.crowns(plugin.economy().ratePerHour(island))));
                plugin.effects().sound(player, Sound.ENTITY_PLAYER_LEVELUP, 1f);
            }
            redraw();
        });
    }

    private void upgrade(Voice voice) {
        int tier = island.winchTier;
        if (tier >= plugin.balance().tiers.size()) {
            set(14, icon(Material.NETHER_STAR, "winch.maxed", Map.of()));
            return;
        }
        Balance.Tier next = plugin.balance().tiers.get(tier);
        List<Component> lore = new ArrayList<>(voice.lore("gui.winch.upgrade.lore", Map.of("rate", voice.crowns(next.crownsPerHour()))));
        lore.addAll(requirements(next.crowns(), next.items()));
        lore.addAll(voice.lore("gui.winch.upgrade-hint", Map.of()));
        set(14, icon(Material.BLAST_FURNACE, voice.text("gui.winch.upgrade.name", Map.of("level", voice.styled("num", Voice.roman(tier + 1)))), lore), c -> {
            Economy.Result result = plugin.economy().upgradeWinch(data, island, tier);
            if (!result.ok()) {
                Failures.tell(plugin, player, result);
            } else {
                plugin.players().save(data, island);
                plugin.messages().chat(player, "msg.winch-upgraded", Map.of("level", voice.styled("num", Voice.roman(island.winchTier)),
                        "cost", voice.costs(result.crowns(), 0, result.items()), "rate", voice.crowns(plugin.economy().ratePerHour(island))));
                plugin.effects().sound(player, Sound.BLOCK_BEACON_ACTIVATE, 1.2f);
            }
            redraw();
        });
    }

    private void collect() {
        Economy.Result result = plugin.economy().collect(data, island);
        if (result.ok()) {
            plugin.players().save(data, island);
            plugin.messages().chat(player, "msg.collected", Map.of("reward", voice().gain(voice().crowns(result.crowns()))));
            plugin.effects().sound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f);
        } else {
            Failures.tell(plugin, player, result);
        }
        redraw();
    }

    private void tasks() {
        Voice voice = voice();
        int slot = 29;
        for (Balance.Task task : plugin.balance().tasks.values()) {
            if (slot > 33) break;
            boolean claimed = data.claimedTasks.contains(task.id());
            boolean ready = !claimed && data.stat(task.stat()) >= task.target();
            Map<String, Object> args = Map.of("done", Math.min(data.stat(task.stat()), task.target()), "total", task.target(),
                    "reward", voice.items(task.item(), task.amount()));
            List<Component> lore = new ArrayList<>(voice.lore("gui.winch.task.lore", args));
            lore.addAll(voice.lore(claimed ? "gui.winch.task-claimed" : ready ? "gui.winch.task-ready" : "gui.winch.task-open", Map.of()));
            set(slot, icon(claimed ? Material.LIME_DYE : ready ? Material.WRITABLE_BOOK : Material.PAPER,
                    voice.text("winch.stats." + task.stat(), Map.of("total", task.target())), lore), !ready ? null : c -> {
                Economy.Result result = plugin.economy().claimTask(data, task.id());
                if (result.ok()) {
                    plugin.players().save(data);
                    plugin.messages().chat(player, "msg.received", Map.of("reward", voice.gain(voice.items(task.item(), task.amount()))));
                } else {
                    Failures.tell(plugin, player, result);
                }
                redraw();
            });
            slot += 2;
        }
    }
}
