package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class MainMenu extends Menu {
    public MainMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 4);
    }

    @Override
    protected Component title() {
        return voice().text("gui.main.title");
    }

    @Override
    protected void draw() {
        set(4, icon(Material.SUNFLOWER, "main.balance", Map.of("crowns", voice().crowns(data.crowns), "shards", voice().shards(data.shards))));
        set(10, icon(Material.FISHING_ROD, data.rodToken == null ? "main.rod-new" : "main.rod", Map.of()),
                c -> go(new RodMenu(plugin, player, data)));
        set(12, icon(Material.ENCHANTED_BOOK, "main.enchants", Map.of()), c -> go(new EnchantsMenu(plugin, player, data)));
        set(14, icon(Material.EMERALD, "main.sell", Map.of("value", voice().crowns(plugin.economy().value(plugin.economy().sellable(data))))),
                c -> go(new SellMenu(plugin, player, data)));
        set(16, icon(Material.PISTON, "main.winch", Map.of()), c -> go(new WinchMenu(plugin, player, data)));
        set(21, icon(Material.BOOKSHELF, "main.collection", Map.of()), c -> go(new CollectionMenu(plugin, player, data)));
        set(23, icon(Material.COMPARATOR, "main.settings", Map.of()), c -> go(new SettingsMenu(plugin, player, data)));
        set(31, icon(Material.BARRIER, "main.close", Map.of()), c -> plugin.sync(player::closeInventory));
        fill();
    }
}
