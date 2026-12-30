package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.bukkit.persistence.PersistentDataType;

/**
 * The Void Rod item is only a key: it carries its owner and a token. Levels and balances live in PlayerData, so a
 * replacement keeps all progress, and every older copy stops working because its token no longer matches.
 */
public final class Rods implements Listener {
    public enum Pose { SLACK, PULL, TAUT }

    public enum Check { NOT_A_ROD, VALID, REPLACED, FOREIGN }

    private final VoidFishingPlugin plugin;
    private final NamespacedKey ownerKey;
    private final NamespacedKey tokenKey;

    public Rods(VoidFishingPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "rod_owner");
        this.tokenKey = new NamespacedKey(plugin, "rod_token");
    }

    public Check check(Player player, ItemStack item) {
        if (!isRod(item)) return Check.NOT_A_ROD;
        ItemMeta meta = item.getItemMeta();
        String owner = meta.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (!player.getUniqueId().toString().equals(owner)) return Check.FOREIGN;
        PlayerData data = plugin.players().get(player);
        String token = meta.getPersistentDataContainer().get(tokenKey, PersistentDataType.STRING);
        // While data is loading the rod cannot be judged; the caller refuses to fish then anyway.
        if (data == null) return Check.VALID;
        return data.rodToken != null && data.rodToken.toString().equals(token) ? Check.VALID : Check.REPLACED;
    }

    private boolean isRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(tokenKey, PersistentDataType.STRING);
    }

    public boolean holds(Player player) {
        return check(player, player.getInventory().getItemInMainHand()) == Check.VALID
                || check(player, player.getInventory().getItemInOffHand()) == Check.VALID;
    }

    public boolean hasValid(Player player) {
        return Arrays.stream(player.getInventory().getContents()).anyMatch(i -> check(player, i) == Check.VALID);
    }

    /** Issues a rod with a fresh token. Returns false without changing anything if there is no free slot. */
    public boolean give(Player player, PlayerData data) {
        if (player.getInventory().firstEmpty() < 0) return false;
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            Check check = check(player, player.getInventory().getItem(slot));
            if (check == Check.VALID || check == Check.REPLACED) player.getInventory().setItem(slot, null);
        }
        UUID token = com.omnessempire.voidfishing.core.Economy.issueRod(data);
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        meta.getPersistentDataContainer().set(tokenKey, PersistentDataType.STRING, token.toString());
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        rod.setItemMeta(meta);
        dress(player, data, rod, Pose.SLACK);
        player.getInventory().addItem(rod);
        plugin.players().save(data);
        return true;
    }

    /** Updates name, enchant list and model on every valid rod the player carries. */
    public void refresh(Player player) {
        PlayerData data = plugin.players().get(player);
        if (data == null) return;
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (check(player, item) != Check.VALID) continue;
            dress(player, data, item, Pose.SLACK);
            player.getInventory().setItem(slot, item);
        }
    }

    /** Changes only the pose of the rod in hand. Does nothing unless this player sees custom animations. */
    public void pose(Player player, Pose pose) {
        if (!plugin.visuals().animations(player)) return;
        for (EquipmentSlot hand : List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND)) {
            ItemStack item = player.getInventory().getItem(hand);
            if (check(player, item) != Check.VALID) continue;
            ItemMeta meta = item.getItemMeta();
            model(player, meta, pose);
            if (item.setItemMeta(meta)) player.getInventory().setItem(hand, item);
            return;
        }
    }

    /**
     * Strings in custom_model_data, read by our override of the vanilla fishing rod definition. Clients without the
     * pack ignore them, so other players never see a missing texture.
     */
    private void model(Player player, ItemMeta meta, Pose pose) {
        boolean textures = plugin.visuals().textures(player);
        boolean animations = plugin.visuals().animations(player);
        if (!textures && !animations) {
            meta.setCustomModelDataComponent(null);
            meta.setUseCooldown(null);
            return;
        }
        CustomModelDataComponent model = meta.getCustomModelDataComponent();
        model.setStrings(List.of(textures ? "omness_void_rod" : "omness_void_rod_vanilla", animations ? "animated" : "static",
                pose.name().toLowerCase(java.util.Locale.ROOT)));
        meta.setCustomModelDataComponent(model);
        if (animations) {
            // The client plays the cast and reel frames from this short item cooldown, without server tasks.
            UseCooldownComponent cooldown = meta.getUseCooldown();
            cooldown.setCooldownSeconds(0.35f);
            cooldown.setCooldownGroup(new NamespacedKey(plugin, "void_rod"));
            meta.setUseCooldown(cooldown);
        } else {
            meta.setUseCooldown(null);
        }
    }

    /** The bought enchants below a heading; no lines at all without one. */
    public static List<Component> enchants(Voice voice, PlayerData data) {
        List<Component> lines = new ArrayList<>();
        for (EnchantId id : EnchantId.values()) {
            if (data.level(id) == 0) continue;
            if (lines.isEmpty()) lines.addAll(voice.lore("rod.enchants", Map.of()));
            lines.addAll(voice.lore("rod.enchant", Map.of("name", voice.raw("enchants." + id.id + ".name"), "level", voice.styled("num", Voice.roman(data.level(id))))));
        }
        return lines;
    }

    private void dress(Player player, PlayerData data, ItemStack item, Pose pose) {
        Voice voice = plugin.messages().voice(player);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(voice.text("rod.name").decoration(TextDecoration.ITALIC, false));
        meta.lore(Voice.blocks(voice.lore("rod.lore", Map.of("player", player.getName())), enchants(voice, data), voice.lore("rod.lost", Map.of())));
        model(player, meta, pose);
        item.setItemMeta(meta);
    }

    // The rod is free to replace, so it must never turn into anything else of value.

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (Arrays.stream(event.getInventory().getMatrix()).anyMatch(this::isRod)) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container c && Arrays.stream(c.getInventory().getContents()).anyMatch(this::isRod)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (isRod(event.getFuel())) event.setCancelled(true);
    }
}
