package com.omnessempire.voidfishing.text;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.TestFiles;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.Reward;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class TextTest {
    private static final Pattern TAG = Pattern.compile("<(/?)([a-z][a-z0-9_-]*)>");
    private final List<String> warnings = new ArrayList<>();
    private final Logger log = Logger.getAnonymousLogger();
    private final Theme theme = new Theme(TestFiles.yaml("theme.yml"));
    private final Voice hr = voice("hr", theme);
    private final Voice en = voice("en", theme);

    TextTest() {
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private Voice voice(String code, Theme theme) {
        var yaml = TestFiles.yaml("lang/" + code + ".yml");
        return new Voice(code, yaml, yaml, theme, log);
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** Compares visible text and style character by character, so different nesting does not matter. */
    private static void assertLooks(String legacy, Component actual) {
        assertEquals(cells(LegacyComponentSerializer.legacyAmpersand().deserialize(legacy)), cells(actual));
    }

    private static List<String> cells(Component root) {
        List<String> cells = new ArrayList<>();
        walk(root, net.kyori.adventure.text.format.Style.empty(), cells);
        return cells;
    }

    private static void walk(Component c, net.kyori.adventure.text.format.Style parent, List<String> out) {
        var style = parent.merge(c.style());
        if (c instanceof net.kyori.adventure.text.TextComponent t) {
            t.content().codePoints().forEach(cp -> {
                boolean bold = style.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD) == net.kyori.adventure.text.format.TextDecoration.State.TRUE;
                // A space has no visible colour.
                out.add(Character.toString(cp) + (cp == ' ' ? "" : "|" + (style.color() == null ? "white" : style.color()) + (bold ? "|bold" : "")));
            });
        }
        c.children().forEach(child -> walk(child, style, out));
    }

    @Test
    void chatLooksExactlyLikeTheSpecification() {
        String prefix = "&2&lFISHING &8» &r";
        Component gear = hr.items("copper_gear", 3);
        assertLooks(prefix + "&fDobiveno &8| &a+&e3× &bBakreni zupčanik", hr.prefixed(hr.text("msg.received", Map.of("reward", hr.gain(gear)))));
        assertLooks(prefix + "&fProdano &8| &c-&e3× &bBakreni zupčanik &8| &a+&e150 &6Kruna",
                hr.prefixed(hr.text("msg.sold", Map.of("items", hr.costs(0, 0, Map.of("copper_gear", 3)), "crowns", hr.gain(hr.crowns(150))))));
        assertLooks(prefix + "&fKupljeno &8| &dMagnet za novčiće &eII &8| &c-&e250 &6Kruna &8| &c-&e10 &dKrhotina",
                hr.prefixed(hr.text("msg.bought", Map.of("what", hr.enchant(EnchantId.COIN_MAGNET, 2), "cost", hr.costs(250, 10, Map.of())))));
        assertLooks(prefix + "&cKupnja nije uspjela. &fNedostaje ti &e35 &6Kruna&f.", hr.prefixed(hr.text("msg.missing", Map.of("missing", hr.amounts(35, 0, Map.of())))));
        assertLooks(prefix + "&fOtvoreni pretinci &e2&8/&e3 &8| &a+&e180 &6Kruna",
                hr.prefixed(hr.text("msg.safe-result", Map.of("done", 2, "total", 3, "reward", hr.gains(Reward.crowns(180))))));
    }

    @Test
    void actionBarAndMenuLookLikeTheSpecificationWithoutPrefix() {
        assertLooks("&dObijanje sefa &8| &fBrojčanici &e2&8/&e3 &8| &e4 &7s", hr.text("puzzle.safecracker.bar", Map.of("done", 2, "total", 3, "seconds", 4)));
        assertLooks("&7Cijena &8» &e250 &6Kruna", hr.lore("gui.enchants.price", Map.of("price", hr.amounts(250, 0, Map.of()))).getFirst());
        assertLooks("&aKlikni za nadogradnju.", hr.lore("gui.enchants.click", Map.of()).getFirst());
    }

    @Test
    void prefixComesFromTheThemeForBothLanguagesAndNeverRepeatsOrLeaksBold() {
        var yaml = TestFiles.yaml("theme.yml");
        yaml.set("prefix", "&4&lTEST &8> &r");
        Theme other = new Theme(yaml);
        for (Voice voice : List.of(voice("hr", other), voice("en", other))) {
            Component message = voice.prefixed(voice.text("msg.locked"));
            assertTrue(plain(message).startsWith("TEST > "));
            assertEquals(4, cells(message).stream().filter(c -> c.endsWith("|bold")).count());
        }
        for (Voice voice : List.of(hr, en)) voice.lines().forEach((key, lines) -> lines.forEach(l -> assertFalse(l.contains("FISHING"), key)));
    }

    @Test
    void numbersAndPluralForms() {
        assertEquals("1.250", hr.number(1250));
        assertEquals("1,250", en.number(1250));
        assertEquals("1.234.567", hr.number(1_234_567));
        assertEquals("12,5%", plain(hr.text("bar.deeper", Map.of("key", "F", "multiplier", BigDecimal.valueOf(1.8), "loss", 0.125))).replaceAll(".* ", ""));
        assertEquals("12.5", en.decimal(new BigDecimal("12.50"), 2));
        assertEquals("0,06", hr.decimal(new BigDecimal("0.06"), 2));
        assertEquals("10", hr.decimal(new BigDecimal("10.0"), 1));
        Map<Long, String> forms = new LinkedHashMap<>(Map.of(1L, "Kruna", 2L, "Krune", 4L, "Krune", 5L, "Kruna", 11L, "Kruna", 12L, "Kruna", 21L, "Kruna", 22L, "Krune", 112L, "Kruna", 0L, "Kruna"));
        forms.forEach((n, word) -> assertEquals(n + " " + word, plain(hr.crowns(n))));
        assertEquals("1 Krhotina", plain(hr.shards(1)));
        assertEquals("2 Krhotine", plain(hr.shards(2)));
        assertEquals("5 Krhotina", plain(hr.shards(5)));
        assertEquals("1 Crown", plain(en.crowns(1)));
        assertEquals("2 Shards", plain(en.shards(2)));
    }

    private static Set<String> placeholders(List<String> lines) {
        Set<String> found = new TreeSet<>();
        Matcher m = TAG.matcher(String.join("\n", lines));
        while (m.find()) found.add(m.group(2));
        // Styles with a closing tag are formatting; without one they are an argument of the same name.
        for (String style : Theme.STYLES) {
            if (String.join("\n", lines).contains("</" + style + ">")) found.remove(style);
        }
        return found;
    }

    @Test
    void bothLanguagesHaveTheSameKeysPlaceholdersAndLineCounts() {
        assertEquals(hr.lines().keySet(), en.lines().keySet());
        hr.lines().forEach((key, lines) -> assertEquals(placeholders(lines), placeholders(en.lines().get(key)), key));
    }

    @Test
    void everyTextRendersWithoutLeftovers() {
        for (Voice voice : List.of(hr, en)) {
            voice.lines().forEach((key, lines) -> {
                for (String line : lines) {
                    // The same name must not be a style and an argument within one line.
                    for (String style : Theme.STYLES) {
                        int open = line.split("<" + style + ">", -1).length - 1;
                        int close = line.split("</" + style + ">", -1).length - 1;
                        assertTrue(close == 0 || open == close, voice.code + " " + key);
                    }
                    assertFalse(line.contains("&"), "raw colour code in " + key);
                }
                Map<String, Object> args = new HashMap<>();
                placeholders(lines).forEach(p -> args.put(p, 3));
                voice.text(key, args);
            });
        }
        assertEquals(List.of(), warnings);
    }

    @Test
    void everyKeyUsedInTheCodeExists() throws Exception {
        Pattern literal = Pattern.compile("\"((?:msg|bar|gui|admin|pack|help|puzzle|word|rod|rarity|state|winch|currency)\\.[a-z0-9_.-]*[a-z0-9])\"");
        Pattern icon = Pattern.compile("icon\\([^;\"]*\"([a-z0-9-]+\\.[a-z0-9.-]*[a-z0-9])\"(?:[^;\"]*\"([a-z0-9-]+\\.[a-z0-9.-]*[a-z0-9])\")?");
        Pattern cell = Pattern.compile("\"((?:safecracker|circuit_hook|treasure_map|keysmith|relic_forge|overcharge|time_capsule|cargo_winch)\\.[a-z-]*[a-z])\"");
        Set<String> missing = new TreeSet<>();
        Set<String> keys = hr.lines().keySet();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                Matcher m = literal.matcher(source);
                while (m.find()) {
                    String key = m.group(1);
                    // Balance.java names paths in balance.yml, and Menu.icon() adds "gui." to its keys.
                    boolean menuIcon = keys.contains("gui." + key + ".name") && keys.contains("gui." + key + ".lore");
                    if (!file.endsWith("Balance.java") && !keys.contains(key) && !isGroup(keys, key) && !menuIcon) missing.add(key);
                }
                if (file.toString().contains("/gui/")) {
                    m = icon.matcher(source);
                    while (m.find()) {
                        for (int g = 1; g <= 2; g++) {
                            if (m.group(g) == null || m.group(g).startsWith("gui.") || m.group(g).startsWith("winch.stats") || keys.contains(m.group(g))) continue;
                            if (!keys.contains("gui." + m.group(g) + ".name") || !keys.contains("gui." + m.group(g) + ".lore")) missing.add("gui." + m.group(g));
                        }
                    }
                }
                m = cell.matcher(source);
                while (m.find()) if (!keys.contains("puzzle." + m.group(1)) && !m.group(1).endsWith("bin-")) missing.add("puzzle." + m.group(1));
            }
        }
        assertEquals(Set.of(), missing);
    }

    private static boolean isGroup(Set<String> keys, String prefix) {
        return keys.stream().anyMatch(k -> k.startsWith(prefix + "."));
    }

    @Test
    void everyConfiguredIdHasTexts() {
        var balance = TestFiles.balance();
        for (Voice voice : List.of(hr, en)) {
            balance.items.keySet().forEach(i -> assertTrue(voice.lines().containsKey("items." + i), i));
            balance.parts.keySet().forEach(i -> assertTrue(voice.lines().containsKey("winch.parts." + i), i));
            balance.tasks.values().forEach(t -> assertTrue(voice.lines().containsKey("winch.stats." + t.stat()), t.stat()));
            for (EnchantId id : EnchantId.values()) {
                for (String part : id.special ? List.of("name", "lore", "effect", "drop") : List.of("name", "lore", "effect")) {
                    assertTrue(voice.lines().containsKey("enchants." + id.id + "." + part), id.id + part);
                }
                // Every value named in the effect text is a real balance.yml value.
                assertTrue(balance.enchant(id).keys().containsAll(placeholders(voice.lines().get("enchants." + id.id + ".effect"))), id.id);
            }
        }
    }

    @Test
    void namesAreTreatedAsPlainText() {
        assertEquals("Vlasnik » <red>&cHaker", plain(hr.lore("rod.lore", Map.of("player", "<red>&cHaker")).getFirst()));
    }
}
