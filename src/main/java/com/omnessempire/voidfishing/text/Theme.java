package com.omnessempire.voidfishing.text;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;

/** theme.yml: the prefix and the named styles that language files refer to. */
public final class Theme {
    public static final List<String> STYLES =
            List.of("text", "num", "gain", "loss", "sep", "crowns", "shards", "enchant", "item", "muted", "ok", "err", "title");

    public final Component prefix;
    private final Map<String, Style> styles = new LinkedHashMap<>();

    public Theme(ConfigurationSection config) {
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();
        prefix = legacy.deserialize(config.getString("prefix", "&2&lFISHING &8» &r"));
        for (String name : STYLES) {
            String code = config.getString("styles." + name, name.equals("title") ? "&8" : "&f");
            Component probe = legacy.deserialize(code + "x").compact();
            if (!"x".equals(((net.kyori.adventure.text.TextComponent) probe).content())) {
                throw new IllegalArgumentException("theme.yml: styles." + name + " is not a list of & codes: " + code);
            }
            styles.put(name, probe.style());
        }
    }

    public Style style(String name) {
        Style style = styles.get(name);
        if (style == null) throw new IllegalArgumentException("Unknown style " + name);
        return style;
    }
}
