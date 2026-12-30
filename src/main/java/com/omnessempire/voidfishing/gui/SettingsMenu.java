package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

final class SettingsMenu extends Menu {
    private static final List<String> DENSITIES = List.of("normal", "reduced", "off");

    SettingsMenu(VoidFishingPlugin plugin, Player player, PlayerData data) {
        super(plugin, player, data, 3);
    }

    @Override
    protected Component title() {
        return voice().text("gui.settings.title");
    }

    @Override
    protected void draw() {
        set(11, icon(Material.WRITABLE_BOOK, "settings.language", Map.of()), c -> {
            plugin.setLanguage(player, data, data.lang.equals("hr") ? "en" : "hr");
            // The window title is fixed when a window opens, so a new one is needed.
            go(new SettingsMenu(plugin, player, data));
        });
        set(13, icon(data.particles.equals("off") ? Material.GUNPOWDER : Material.BLAZE_POWDER, "settings.particles",
                Map.of("state", voice().text("state." + data.particles))), c -> {
            data.particles = DENSITIES.get((DENSITIES.indexOf(data.particles) + 1) % DENSITIES.size());
            plugin.players().save(data);
            redraw();
        });
        set(15, icon(Material.NOTE_BLOCK, "settings.sounds", Map.of("state", voice().text(data.sounds ? "state.on" : "state.off"))), c -> {
            data.sounds = !data.sounds;
            plugin.players().save(data);
            redraw();
        });
        back(22, new MainMenu(plugin, player, data));
        fill();
    }
}
