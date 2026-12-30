package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class SellMenu extends Menu {
    /** The most valuable items named on the button that sells everything; more would not fit on a small screen. */
    private static final int LISTED = 8;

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
            ItemStack icon = icon(material(item.icon()), voice.styled("head", voice.raw("items." + item.id())), voice.lore("gui." + key + ".lore",
                    Map.of("category", voice.raw("category." + item.category()), "count", amount, "price", voice.crowns(item.value()), "total", voice.crowns(item.value() * amount))));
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
            List<Component> rows = new ArrayList<>(voice.lore("gui.sell.all.items", Map.of()));
            all.entrySet().stream().sorted(Comparator.comparingLong(i -> -worth(i))).limit(LISTED).forEach(i -> rows.addAll(voice.lore("gui.sell.all.item",
                    Map.of("item", voice.raw("items." + i.getKey()), "count", i.getValue(), "total", worth(i)))));
            if (all.size() > LISTED) rows.addAll(voice.lore("gui.sell.all.more", Map.of("count", all.size() - LISTED)));
            set(49, icon(Material.EMERALD_BLOCK, voice.text("gui.sell.all.name"), Voice.blocks(voice.lore("gui.sell.all.lore", Map.of()), rows,
                    voice.lore("gui.sell.all.total", Map.of("total", voice.crowns(plugin.economy().value(all)))))), c -> sell(all));
        }
        set(4, balance());
        back(45, new MainMenu(plugin, player, data));
        fill();
    }

    private long worth(Map.Entry<String, Integer> item) {
        return plugin.economy().value(Map.of(item.getKey(), item.getValue()));
    }

    private void sell(Map<String, Integer> items) {
        Economy.Result result = plugin.economy().sell(data, items);
        if (!result.ok()) {
            Failures.tell(plugin, player, result);
        } else {
            plugin.players().save(data);
            Voice voice = voice();
            // A long list would flood the chat; the menu already showed it.
            Component sold = items.size() <= 3 ? voice.rows("-", 0, 0, items)
                    : voice.text("msg.sold-many", Map.of("count", items.values().stream().mapToInt(Integer::intValue).sum()));
            plugin.messages().chat(player, "msg.sold", Map.of("items", sold, "reward", voice.rows(Reward.crowns(result.crowns()))));
            plugin.effects().sound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2f);
        }
        redraw();
    }
}
