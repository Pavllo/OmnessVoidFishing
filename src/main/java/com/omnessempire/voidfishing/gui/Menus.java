package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.puzzle.Puzzle;
import com.omnessempire.voidfishing.core.puzzle.Puzzles;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Opens menus and guards them: nothing can be moved into, out of or inside a menu by any kind of click. */
public final class Menus implements Listener {
    private final VoidFishingPlugin plugin;
    private int tick;

    public Menus(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    public void openMain(Player player) {
        PlayerData data = plugin.players().require(player);
        if (data != null) new MainMenu(plugin, player, data).open();
    }

    public void openChallenge(Player player, EnchantId type) {
        PlayerData data = plugin.players().get(player);
        if (data == null || !player.isOnline()) return;
        Puzzle puzzle = Puzzles.create(plugin.balance(), type, Math.max(1, data.level(type)), ThreadLocalRandom.current());
        if (!new ChallengeMenu(plugin, player, data, puzzle).open()) {
            plugin.messages().chat(player, "msg.challenge-blocked", Map.of("enchant", plugin.messages().voice(player).enchant(type)));
        }
    }

    public Menu current(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu menu ? menu : null;
    }

    public void redraw(Player player) {
        Menu menu = current(player);
        if (menu != null) menu.redraw();
    }

    public void tick() {
        if (++tick % 2 != 0) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            Menu menu = current(player);
            if (menu != null) menu.tick(tick);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Menu menu)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        // The third event of a fast double click would repeat an action the player did not ask for.
        switch (event.getClick()) {
            case LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT -> menu.click(event.getSlot(), event.getClick());
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Menu) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof Menu menu) menu.closed();
    }

    /** Settles open challenges and closes every menu. */
    public void shutdown() {
        for (Player player : List.copyOf(plugin.getServer().getOnlinePlayers())) {
            Menu menu = current(player);
            if (menu == null) continue;
            menu.closed();
            player.closeInventory();
        }
    }
}
