package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class SellMenu extends Menu {
    SellMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 6);
    }

    @Override
    protected Component title() {
        return voice().text("gui.sell.title");
    }

    @Override
    protected void draw() {
        Voice voice = voice();
        int slot = 9;
        for (Balance.Item item : plugin.balance().items.values()) {
            int amount = data.count(item.id());
            if (amount == 0 || slot >= 45) continue;
            boolean kept = data.kept.contains(item.id());
            String key = !item.sellable() ? "sell.part" : kept ? "sell.kept" : "sell.item";
            ItemStack icon = icon(material(item.icon()), voice.items(item.id(), amount), voice.lore("gui." + key + ".lore",
                    Map.of("price", voice.crowns(item.value()), "total", voice.crowns(item.value() * amount))));
            icon.setAmount(Math.clamp(amount, 1, icon.getMaxStackSize()));
            if (kept) icon.editMeta(m -> m.setEnchantmentGlintOverride(true));
            set(slot++, icon, !item.sellable() ? null : click -> {
                if (click.isRightClick()) {
                    if (!data.kept.remove(item.id())) data.kept.add(item.id());
                    plugin.players().touch(data);
                    redraw();
                } else if (!data.kept.contains(item.id())) {
                    sell(Map.of(item.id(), amount));
                }
            });
        }
        if (slot == 9) set(22, icon(Material.COBWEB, "sell.empty", Map.of()));
        Map<String, Integer> all = plugin.economy().sellable(data);
        if (!all.isEmpty()) {
            List<Component> lore = new ArrayList<>();
            all.forEach((id, n) -> {
                if (lore.size() < 18) lore.add(voice.text("gui.sell.line", Map.of("item", voice.items(id, n), "total", voice.crowns(plugin.economy().value(Map.of(id, n))))));
            });
            lore.addAll(voice.lore("gui.sell.all.lore", Map.of("total", voice.crowns(plugin.economy().value(all)))));
            set(49, icon(Material.EMERALD_BLOCK, voice.text("gui.sell.all.name"), lore), c -> sell(all));
        }
        set(4, icon(Material.SUNFLOWER, "main.balance", Map.of("crowns", voice.crowns(data.crowns), "shards", voice.shards(data.shards))));
        back(45, new MainMenu(plugin, player, data));
        fill();
    }

    private void sell(Map<String, Integer> items) {
        Economy.Result result = plugin.economy().sell(data, items);
        if (!result.ok()) {
            Failures.tell(plugin, player, result);
        } else {
            plugin.players().save(data);
            Voice voice = voice();
            // A long list would flood the chat; the menu already showed it.
            Component sold = items.size() <= 3 ? voice.costs(0, 0, items)
                    : voice.text("msg.sold-many", Map.of("count", items.values().stream().mapToInt(Integer::intValue).sum()));
            plugin.messages().chat(player, "msg.sold", Map.of("items", sold, "crowns", voice.gain(voice.crowns(result.crowns()))));
            plugin.effects().sound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2f);
        }
        redraw();
    }
}
