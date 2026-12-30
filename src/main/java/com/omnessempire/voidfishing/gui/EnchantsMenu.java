package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class EnchantsMenu extends Menu {
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 19, 20, 21, 22, 23, 24};

    EnchantsMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 5);
    }

    @Override
    protected Component title() {
        return voice().text("gui.enchants.title");
    }

    @Override
    protected void draw() {
        for (EnchantId id : EnchantId.values()) {
            set(SLOTS[id.ordinal()], describe(this, id, false), c -> {
                Balance.Enchant e = plugin.balance().enchant(id);
                if (data.level(id) < e.maxLevel && data.stat("catches") >= e.unlockCatches) go(new Confirm(plugin, player, data, id));
            });
        }
        set(16, icon(Material.SUNFLOWER, "main.balance", Map.of("crowns", voice().crowns(data.crowns), "shards", voice().shards(data.shards))));
        back(40, new MainMenu(plugin, player, data));
        fill();
    }

    /** Every balance.yml value of a level, typed so the language layer formats it correctly. */
    static Map<String, Object> values(Balance balance, Voice voice, EnchantId id, int level) {
        Balance.Enchant e = balance.enchant(id);
        Map<String, Object> args = new HashMap<>();
        for (String key : e.keys()) {
            double v = e.value(key, level);
            args.put(key, switch (key) {
                case "bonus", "chance", "accuracy", "loss", "rare-chance", "industrial-chance", "edge-share" -> v;
                case "pouch", "base", "crowns" -> voice.crowns(Math.round(v));
                case "shards" -> voice.shards(Math.round(v));
                case "reward" -> id == EnchantId.KEYSMITH ? voice.shards(Math.round(v)) : voice.crowns(Math.round(v));
                case "multiplier", "growth", "radius" -> BigDecimal.valueOf(v);
                default -> key.endsWith("-ms") ? BigDecimal.valueOf(v / 1000) : (Object) Math.round(v);
            });
        }
        return args;
    }

    private static ItemStack describe(Menu menu, EnchantId id, boolean confirming) {
        VoidFishingPlugin plugin = menu.plugin;
        PlayerData data = menu.data;
        Voice voice = menu.voice();
        Balance.Enchant e = plugin.balance().enchant(id);
        int level = data.level(id);
        boolean unlocked = data.stat("catches") >= e.unlockCatches;
        List<Component> lore = new ArrayList<>(voice.lore("enchants." + id.id + ".lore", Map.of()));
        lore.add(Component.empty());
        lore.addAll(voice.lore("gui.enchants.level", Map.of("level", voice.styled("num", Voice.roman(level)), "max", voice.styled("num", Voice.roman(e.maxLevel)))));
        if (level > 0) {
            lore.addAll(voice.lore("gui.enchants.current", Map.of("effect", voice.text("enchants." + id.id + ".effect", values(plugin.balance(), voice, id, level)))));
        }
        if (level >= e.maxLevel) {
            lore.addAll(voice.lore("gui.enchants.maxed", Map.of()));
        } else {
            long crowns = e.costCrowns(level + 1);
            long shards = e.costShards(level + 1);
            lore.addAll(voice.lore("gui.enchants.next", Map.of("effect", voice.text("enchants." + id.id + ".effect", values(plugin.balance(), voice, id, level + 1)))));
            lore.addAll(voice.lore("gui.enchants.price", Map.of("price", voice.amounts(crowns, shards, Map.of()))));
            if (!unlocked) {
                lore.addAll(voice.lore("gui.enchants.locked", Map.of("done", data.stat("catches"), "total", e.unlockCatches)));
            } else if (data.crowns >= crowns && data.shards >= shards) {
                lore.addAll(voice.lore("gui.enchants.after", Map.of("crowns", voice.crowns(data.crowns - crowns), "shards", voice.shards(data.shards - shards))));
                if (!confirming) lore.addAll(voice.lore("gui.enchants.click", Map.of()));
            } else {
                lore.addAll(voice.lore("gui.enchants.missing", Map.of("missing",
                        voice.amounts(Math.max(0, crowns - data.crowns), Math.max(0, shards - data.shards), Map.of()))));
            }
        }
        ItemStack item = icon(menu.material(id.icon), level == 0 ? voice.enchant(id) : voice.enchant(id, level), lore);
        item.setAmount(Math.max(1, level));
        if (level > 0) item.editMeta(m -> m.setEnchantmentGlintOverride(true));
        plugin.menuIcons().enchant(menu.player, item, id, level >= e.maxLevel);
        return item;
    }

    private static final class Confirm extends Menu {
        private final EnchantId id;

        Confirm(VoidFishingPlugin plugin, Player player, PlayerData data, EnchantId id) {
            super(plugin, player, data, 3);
            this.id = id;
        }

        @Override
        protected Component title() {
            return voice().text("gui.confirm.title");
        }

        @Override
        protected void draw() {
            int level = data.level(id);
            set(13, describe(this, id, true));
            if (level < plugin.balance().enchant(id).maxLevel) {
                set(11, icon(Material.LIME_CONCRETE, "confirm.buy", Map.of("enchant", voice().enchant(id, level + 1))), c -> buy(level));
            }
            set(15, icon(Material.RED_CONCRETE, "confirm.cancel", Map.of()), c -> go(new EnchantsMenu(plugin, player, data)));
            fill();
        }

        private void buy(int shownLevel) {
            Economy.Result result = plugin.economy().buyEnchant(data, id, shownLevel);
            Voice voice = voice();
            if (result.ok()) {
                plugin.players().save(data);
                plugin.rods().refresh(player);
                plugin.messages().chat(player, "msg.bought", Map.of("what", voice.enchant(id, data.level(id)),
                        "cost", voice.costs(result.crowns(), result.shards(), Map.of())));
                plugin.effects().sound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.5f);
                go(new EnchantsMenu(plugin, player, data));
            } else {
                Failures.tell(plugin, player, result);
                redraw();
            }
        }
    }
}
