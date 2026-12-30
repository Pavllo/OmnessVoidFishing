package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** A window whose items are only pictures. {@link Menus} cancels every click and calls the slot's action instead. */
public abstract class Menu implements InventoryHolder {
    protected final VoidFishingPlugin plugin;
    protected final Player player;
    protected final PlayerData data;
    private final int rows;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
    private Inventory inventory;

    protected Menu(VoidFishingPlugin plugin, Player player, PlayerData data, int rows) {
        this.plugin = plugin;
        this.player = player;
        this.data = data;
        this.rows = rows;
    }

    protected abstract Component title();

    protected abstract void draw();

    /** Called every 2 ticks while open. */
    protected void tick(int tick) {}

    protected void closed() {}

    public final boolean open() {
        inventory = plugin.getServer().createInventory(this, rows * 9, voice().styled("head", PlainTextComponentSerializer.plainText().serialize(title())));
        redraw();
        return player.openInventory(inventory) != null;
    }

    public final void redraw() {
        actions.clear();
        inventory.clear();
        draw();
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    void click(int slot, ClickType type) {
        Consumer<ClickType> action = actions.get(slot);
        if (action != null) action.accept(type);
    }

    protected final Voice voice() {
        return plugin.messages().voice(player);
    }

    protected final void set(int slot, ItemStack item, Consumer<ClickType> action) {
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
    }

    protected final void set(int slot, ItemStack item) {
        set(slot, item, null);
    }

    /** Opens another menu after the current click has been fully handled. */
    protected final void go(Menu next) {
        plugin.sync(() -> {
            if (player.isOnline() && plugin.players().get(player) == data) next.open();
        });
    }

    protected final void back(int slot, Menu parent) {
        set(slot, icon(Material.ARROW, voice().text("gui.back.name"), List.of()), c -> go(parent));
    }

    protected final void fill() {
        ItemStack pane = icon(Material.GRAY_STAINED_GLASS_PANE, Component.empty(), List.of());
        pane.editMeta(m -> m.setHideTooltip(true));
        for (int i = 0; i < inventory.getSize(); i++) if (inventory.getItem(i) == null) inventory.setItem(i, pane);
    }

    protected final ItemStack icon(Material material, String key, Map<String, ?> args) {
        return icon(material, voice().text("gui." + key + ".name", args), voice().lore("gui." + key + ".lore", args));
    }

    protected final ItemStack balance() {
        return icon(Material.SUNFLOWER, "main.balance", Map.of("crowns", data.crowns, "shards", data.shards));
    }

    /** One row for each part of a price: ticked, or crossed with how much of it the player has. */
    protected final List<Component> price(long crowns, long shards, Map<String, Integer> items) {
        List<Component> rows = new ArrayList<>();
        items.forEach((id, need) -> rows.addAll(price("items." + id, data.count(id), need)));
        if (crowns > 0) rows.addAll(price("currency.crowns.name", data.crowns, crowns));
        if (shards > 0) rows.addAll(price("currency.shards.name", data.shards, shards));
        return rows;
    }

    private List<Component> price(String what, long have, long need) {
        Voice voice = voice();
        return voice.lore(have >= need ? "gui.price.met" : "gui.price.unmet",
                Map.of("what", voice.raw(what), "have", voice.number(have), "need", voice.number(need)));
    }

    /** The last line below a price: the action, or that something is still missing. */
    protected final List<Component> action(String key, long crowns, long shards, Map<String, Integer> items) {
        boolean enough = data.crowns >= crowns && data.shards >= shards && items.entrySet().stream().allMatch(i -> data.count(i.getKey()) >= i.getValue());
        return voice().lore(enough ? key : "gui.price.missing", Map.of());
    }

    public static ItemStack icon(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        meta.lore(lore.stream().map(l -> l.decoration(TextDecoration.ITALIC, false)).toList());
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }

    /** Falls back to paper when a configured material name does not exist. */
    protected final Material material(String name) {
        Material material = Material.matchMaterial(name);
        return material == null || !material.isItem() ? Material.PAPER : material;
    }
}
