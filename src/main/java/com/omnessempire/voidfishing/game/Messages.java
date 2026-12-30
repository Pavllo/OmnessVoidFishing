package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.text.Voice;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Picks the language of the receiver. Chat gets the prefix exactly here; the action bar never does. */
public final class Messages {
    private final VoidFishingPlugin plugin;
    private final Map<String, Voice> voices;

    public Messages(VoidFishingPlugin plugin, Map<String, Voice> voices) {
        this.plugin = plugin;
        this.voices = voices;
    }

    public Voice voice(CommandSender to) {
        PlayerData data = to instanceof Player player && plugin.players() != null ? plugin.players().get(player) : null;
        return voices.getOrDefault(data == null ? plugin.settings().language() : data.lang, voices.get("hr"));
    }

    public void chat(CommandSender to, String key) {
        chat(to, key, Map.of());
    }

    public void chat(CommandSender to, String key, Map<String, ?> args) {
        chat(to, voice(to).lore(key, args));
    }

    /** One line is an ordinary message, several lines are a block with a title. */
    public void chat(CommandSender to, List<Component> lines) {
        if (!lines.isEmpty()) to.sendMessage(voice(to).message(lines));
    }

    public void bar(Player to, String key, Map<String, ?> args) {
        to.sendActionBar(voice(to).text(key, args));
    }
}
