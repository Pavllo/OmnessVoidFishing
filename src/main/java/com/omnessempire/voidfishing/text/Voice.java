package com.omnessempire.voidfishing.text;

import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;

/**
 * One language. Templates hold word order and named style tags such as {@code <num>}; the theme decides how a
 * style looks and the game passes the values.
 *
 * <p>Argument types: Integer/Long are styled numbers, Double is a share shown as a percentage, BigDecimal is a
 * decimal number, Component is inserted as is, and String is always plain text, so names cannot inject tags.
 */
public final class Voice {
    private static final MiniMessage MINI = MiniMessage.builder().tags(TagResolver.empty()).build();
    private static final Pattern LEFTOVER = Pattern.compile("</?[a-z][a-z0-9_-]*>");

    public final String code;
    private final Map<String, List<String>> lines = new LinkedHashMap<>();
    private final Theme theme;
    private final TagResolver styles;
    private final Logger log;

    public Voice(String code, ConfigurationSection file, ConfigurationSection defaults, Theme theme, Logger log) {
        this.code = code;
        this.theme = theme;
        this.log = log;
        read(defaults);
        read(file);
        TagResolver.Builder builder = TagResolver.builder();
        for (String style : Theme.STYLES) builder.tag(style, Tag.styling(b -> b.merge(theme.style(style))));
        styles = builder.build();
    }

    private void read(ConfigurationSection file) {
        for (String key : file.getKeys(true)) {
            if (file.isConfigurationSection(key)) continue;
            lines.put(key, file.isList(key) ? file.getStringList(key) : List.of(file.getString(key, "")));
        }
    }

    public Map<String, List<String>> lines() {
        return lines;
    }

    public Component text(String key) {
        return text(key, Map.of());
    }

    public Component text(String key, Map<String, ?> args) {
        List<String> found = lines.get(key);
        if (found == null) {
            log.warning("Missing text " + key + " in " + code);
            return Component.text(key);
        }
        return render(key, String.join(" ", found), args);
    }

    public List<Component> lore(String key, Map<String, ?> args) {
        List<String> found = lines.get(key);
        if (found == null) {
            log.warning("Missing text " + key + " in " + code);
            return List.of();
        }
        List<Component> result = new ArrayList<>();
        for (String line : found) result.add(render(key, line, args).decoration(TextDecoration.ITALIC, false));
        return result;
    }

    public String raw(String key) {
        return String.join(" ", lines.getOrDefault(key, List.of(key)));
    }

    private Component render(String key, String template, Map<String, ?> args) {
        TagResolver.Builder resolver = TagResolver.builder().resolver(styles);
        args.forEach((name, value) -> resolver.resolver(Placeholder.component(name, value(value))));
        Component body = Component.text().style(theme.style("text")).append(MINI.deserialize(template, resolver.build())).build();
        if (template.indexOf('<') >= 0 && LEFTOVER.matcher(PlainTextComponentSerializer.plainText().serialize(body)).find()) {
            log.warning("Unfilled placeholder in " + code + " " + key + ": " + PlainTextComponentSerializer.plainText().serialize(body));
        }
        return body;
    }

    private Component value(Object value) {
        return switch (value) {
            case Component c -> c;
            case Integer i -> num(i);
            case Long l -> num(l);
            case Double share -> styled("num", decimal(BigDecimal.valueOf(share * 100), 1) + "%");
            case BigDecimal d -> styled("num", decimal(d, 2));
            default -> Component.text(String.valueOf(value));
        };
    }

    // Numbers

    public String number(long value) {
        String digits = Long.toString(Math.abs(value));
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) text.append(code.equals("hr") ? '.' : ',');
            text.append(digits.charAt(i));
        }
        return (value < 0 ? "-" : "") + text;
    }

    public String decimal(BigDecimal value, int places) {
        BigDecimal rounded = value.setScale(places, RoundingMode.HALF_UP).stripTrailingZeros();
        BigDecimal whole = rounded.setScale(0, RoundingMode.DOWN);
        String fraction = rounded.subtract(whole).abs().toPlainString();
        return number(whole.longValueExact()) + (fraction.length() > 2 && rounded.scale() > 0
                ? (code.equals("hr") ? "," : ".") + fraction.substring(2) : "");
    }

    public Component num(long value) {
        return styled("num", number(value));
    }

    public Component styled(String style, String text) {
        return Component.text(text, theme.style(style));
    }

    public static String roman(int level) {
        String[] numerals = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return level < numerals.length ? numerals[level] : Integer.toString(level);
    }

    // Currencies

    /** Croatian has three forms: 1 Kruna, 2 Krune, 5 Kruna, 11 Kruna, 21 Kruna, 22 Krune. */
    public String form(long amount) {
        if (!code.equals("hr")) return amount == 1 ? "one" : "many";
        long tens = Math.abs(amount) % 100;
        long ones = tens % 10;
        if (tens >= 11 && tens <= 14) return "many";
        return ones == 1 ? "one" : ones >= 2 && ones <= 4 ? "few" : "many";
    }

    public Component crowns(long amount) {
        return currency("crowns", amount);
    }

    public Component shards(long amount) {
        return currency("shards", amount);
    }

    private Component currency(String id, long amount) {
        return Component.text().append(num(amount), Component.space(), styled(id, raw("currency." + id + "." + form(amount)))).build();
    }

    public Component gain(Component amount) {
        return Component.text().append(styled("gain", "+"), amount).build();
    }

    public Component loss(Component amount) {
        return Component.text().append(styled("loss", "-"), amount).build();
    }

    // Names

    public Component item(String id) {
        return styled("item", raw("items." + id));
    }

    public Component items(String id, long amount) {
        return Component.text().append(styled("num", number(amount) + "×"), Component.space(), item(id)).build();
    }

    public Component enchant(EnchantId id) {
        return styled("enchant", raw("enchants." + id.id + ".name"));
    }

    public Component enchant(EnchantId id, int level) {
        return Component.text().append(enchant(id), Component.space(), styled("num", roman(level))).build();
    }

    public Component separator() {
        return styled("sep", " | ");
    }

    public Component join(List<Component> parts) {
        return Component.join(JoinConfiguration.separator(separator()), parts);
    }

    /** "+3× Copper Gear | +150 Crowns | +2 Shards", from the booked amounts. */
    public Component gains(Reward reward) {
        List<Component> parts = new ArrayList<>();
        reward.items().forEach((id, n) -> parts.add(gain(items(id, n))));
        if (reward.crowns() > 0) parts.add(gain(crowns(reward.crowns())));
        if (reward.shards() > 0) parts.add(gain(shards(reward.shards())));
        return parts.isEmpty() ? text("word.nothing") : join(parts);
    }

    public Component costs(long crowns, long shards, Map<String, Integer> items) {
        List<Component> parts = new ArrayList<>();
        items.forEach((id, n) -> parts.add(loss(items(id, n))));
        if (crowns > 0) parts.add(loss(crowns(crowns)));
        if (shards > 0) parts.add(loss(shards(shards)));
        return join(parts);
    }

    /** Amounts without a sign: prices and what is missing. */
    public Component amounts(long crowns, long shards, Map<String, Integer> items) {
        List<Component> parts = new ArrayList<>();
        items.forEach((id, n) -> parts.add(items(id, n)));
        if (crowns > 0) parts.add(crowns(crowns));
        if (shards > 0) parts.add(shards(shards));
        return join(parts);
    }

    public Component prefixed(Component body) {
        return Component.text().append(theme.prefix, body).build();
    }
}
