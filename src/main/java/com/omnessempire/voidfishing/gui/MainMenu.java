package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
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
        set(4, balance());
        set(10, icon(Material.FISHING_ROD, data.rodToken == null ? "main.rod-new" : "main.rod", Map.of("catches", data.stat("catches"))),
                c -> go(new RodMenu(plugin, player, data)));
        set(12, icon(Material.ENCHANTED_BOOK, "main.enchants", Map.of("done", Arrays.stream(EnchantId.values()).filter(e -> data.level(e) > 0).count(),
                "total", EnchantId.values().length)), c -> go(new EnchantsMenu(plugin, player, data)));
        set(14, icon(Material.EMERALD, "main.sell", Map.of("value", voice().crowns(plugin.economy().value(plugin.economy().sellable(data))))),
                c -> go(new SellMenu(plugin, player, data)));
        set(16, icon(Material.PISTON, "main.winch", Map.of()), c -> go(new WinchMenu(plugin, player, data)));
        List<Balance.Item> collection = Stream.of("relic", "season1").flatMap(c -> plugin.balance().category(c).stream()).toList();
        set(21, icon(Material.BOOKSHELF, "main.collection", Map.of("done", collection.stream().filter(i -> data.discovered.contains(i.id())).count(),
                "total", collection.size())), c -> go(new CollectionMenu(plugin, player, data)));
        set(23, icon(Material.COMPARATOR, "main.settings", Map.of()), c -> go(new SettingsMenu(plugin, player, data)));
        set(31, icon(Material.BARRIER, "main.close", Map.of()), c -> plugin.sync(player::closeInventory));
        fill();
    }
}
