package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.EnchantId;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Swaps in the pack's enchant icon, only for a player whose client has loaded the pack. */
public final class Icons {
    private final VoidFishingPlugin plugin;

    public Icons(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    /** @param highlight use the animated frame when custom animations are on */
    public void enchant(Player player, ItemStack item, EnchantId id, boolean highlight) {
        if (!plugin.visuals().textures(player)) return;
        String folder = highlight && plugin.visuals().animations(player) ? "enchant_animated/" : "enchant/";
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("omnessvoidfishing", folder + id.id)));
    }
}
