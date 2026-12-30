package com.omnessempire.voidfishing.text;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;

/**
 * theme.yml: the prefix and the four colours of everything the plugin writes. Language files use named styles such as
 * {@code <num>}, which say what a value is; the theme draws each of them in one of the four colours.
 */
public final class Theme {
    /** The colours and their defaults. */
    public static final Map<String, String> COLOURS = Map.of("accent", "&#a879ff", "text", "&f", "muted", "&7", "alert", "&c");
    public static final List<String> STYLES =
            List.of("text", "num", "gain", "loss", "sep", "crowns", "shards", "enchant", "item", "muted", "ok", "err", "head", "line");
    /** Styles that are not drawn in the accent colour. */
    private static final Map<String, String> OTHERS = Map.of("text", "text", "muted", "muted", "line", "muted", "loss", "alert", "err", "alert");

    public final Component prefix;
    private final Map<String, Style> styles = new LinkedHashMap<>();

    public Theme(ConfigurationSection config) {
        Map<String, Style> colours = new LinkedHashMap<>();
        COLOURS.forEach((name, code) -> colours.put(name, colour("colors." + name, config.getString("colors." + name, code))));
        for (String name : STYLES) styles.put(name, colours.get(OTHERS.getOrDefault(name, "accent")));
        styles.computeIfPresent("head", (name, style) -> style.decorate(TextDecoration.BOLD));
        // Drawn through spaces. Its shadow would cover the line itself.
        styles.computeIfPresent("line", (name, style) -> style.decorate(TextDecoration.STRIKETHROUGH).shadowColor(ShadowColor.none()));
        prefix = Component.text().style(colours.get("accent"))
                .append(LegacyComponentSerializer.legacyAmpersand().deserialize(config.getString("prefix", "&lFISHING &7» &r"))).build();
    }

    private static Style colour(String path, String code) {
        Component probe = LegacyComponentSerializer.legacyAmpersand().deserialize(code + "x").compact();
        if (!"x".equals(((TextComponent) probe).content())) {
            throw new IllegalArgumentException("theme.yml: " + path + " is not a list of & codes: " + code);
        }
        return probe.style();
    }

    public Style style(String name) {
        Style style = styles.get(name);
        if (style == null) throw new IllegalArgumentException("Unknown style " + name);
        return style;
    }
}
