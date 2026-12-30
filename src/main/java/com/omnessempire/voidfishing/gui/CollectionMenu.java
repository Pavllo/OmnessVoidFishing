package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

final class CollectionMenu extends Menu {
    CollectionMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 6);
    }

    @Override
    protected Component title() {
        return voice().text("gui.collection.title");
    }

    @Override
    protected void draw() {
        section("relic", Material.ANVIL, 9);
        section("season1", Material.CLOCK, 27);
        back(49, new MainMenu(plugin, player, data));
        fill();
    }

    /** Selling an item keeps its entry in {@code discovered}, so it stays revealed here. */
    private void section(String category, Material header, int start) {
        Voice voice = voice();
        List<Balance.Item> items = plugin.balance().category(category);
        long found = items.stream().filter(i -> data.discovered.contains(i.id())).count();
        set(start, icon(header, "collection." + category, Map.of("done", found, "total", items.size())));
        for (int i = 0; i < Math.min(items.size(), 16); i++) {
            Balance.Item item = items.get(i);
            int slot = start + 1 + i + (i >= 8 ? 1 : 0);
            String rarity = item.rare() ? "rare" : "common";
            if (data.discovered.contains(item.id())) {
                set(slot, icon(material(item.icon()), voice.styled("head", voice.raw("items." + item.id())), voice.lore("gui.collection.found",
                        Map.of("category", voice.raw("category." + category), "rarity", voice.text("rarity." + rarity),
                                "price", voice.crowns(item.value()), "count", data.count(item.id())))));
            } else {
                set(slot, icon(Material.GRAY_DYE, voice.text("gui.collection.unknown"), voice.lore("gui.collection.hint-" + category,
                        Map.of("rarity", voice.text("rarity." + rarity)))));
            }
        }
    }
}
