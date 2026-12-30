package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class RodMenu extends Menu {
    RodMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 3);
    }

    @Override
    protected Component title() {
        return voice().text("gui.rod.title");
    }

    @Override
    protected void draw() {
        ItemStack rod = icon(Material.FISHING_ROD, "rod.stats", Map.of("catches", data.stat("catches"), "precise", data.stat("precise"),
                "challenges", data.stat("challenges")));
        List<Component> lore = new java.util.ArrayList<>(rod.lore());
        for (EnchantId id : EnchantId.values()) {
            if (data.level(id) > 0) lore.add(voice().enchant(id, data.level(id)).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        }
        rod.lore(lore);
        set(11, rod);
        boolean has = plugin.rods().hasValid(player);
        String state = has ? "rod.have" : data.rodToken == null ? "rod.claim" : "rod.replace";
        set(13, icon(has ? Material.LIME_DYE : Material.CHEST, state, Map.of()), has ? null : c -> claim());
        set(15, icon(Material.BOOK, "rod.how", Map.of()));
        back(22, new MainMenu(plugin, player, data));
        fill();
    }

    private void claim() {
        if (plugin.rods().hasValid(player)) return;
        boolean first = data.rodToken == null;
        plugin.messages().chat(player, !plugin.rods().give(player, data) ? "msg.inventory-full" : first ? "msg.rod-given" : "msg.rod-restored");
        redraw();
    }
}
