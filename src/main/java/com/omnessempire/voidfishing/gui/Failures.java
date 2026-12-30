package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Economy;
import java.util.Map;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** One explanation per reason a transaction was refused, always with what is missing. */
final class Failures {
    private Failures() {}

    static void tell(VoidFishingPlugin plugin, Player player, Economy.Result result) {
        switch (result.status()) {
            case NO_CROWNS, NO_SHARDS, NO_ITEMS -> plugin.messages().chat(player, "msg.missing",
                    Map.of("missing", plugin.messages().voice(player).amounts(result.crowns(), result.shards(), result.items())));
            case MAX_LEVEL -> plugin.messages().chat(player, "msg.max-level");
            case LOCKED -> plugin.messages().chat(player, "msg.locked");
            case NOT_MEMBER -> plugin.messages().chat(player, "msg.not-member");
            case NOT_DONE -> plugin.messages().chat(player, "msg.task-not-done");
            case EMPTY -> plugin.messages().chat(player, "msg.nothing-there");
            default -> plugin.messages().chat(player, "msg.stale");
        }
        plugin.effects().sound(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f);
    }
}
