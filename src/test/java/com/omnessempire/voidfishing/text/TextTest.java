package com.omnessempire.voidfishing.text;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.TestFiles;
import com.omnessempire.voidfishing.core.Balance;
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
    private final Balance balance = TestFiles.balance();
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

    /** Compares visible text and style character by character, so different nesting does not matter. {a} is the accent colour. */
    private static void assertLooks(String legacy, Component actual) {
        assertEquals(cells(LegacyComponentSerializer.legacyAmpersand().deserialize(legacy.replace("{a}", "&#a879ff"))), cells(actual));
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
                // Spaces and line breaks have no visible colour.
                out.add(Character.toString(cp) + (cp == ' ' || cp == '\n' ? "" : "|" + (style.color() == null ? "white" : style.color()) + (bold ? "|bold" : "")));
            });
        }
        c.children().forEach(child -> walk(child, style, out));
    }

    @Test
    void chatIsOneLineOrABlockWithATitle() {
        String prefix = "{a}&lFISHING &7» ";
        assertLooks(prefix + "&cNedostaje ti {a}35 Kruna&f.", hr.message(hr.lore("msg.missing", Map.of("missing", hr.amounts(35, 0, Map.of())))));
        assertLooks(prefix + "&fDobiveno: {a}+3× Bakreni zupčanik&7, {a}+2 Krhotine",
                hr.message(hr.lore("msg.received", Map.of("reward", hr.gains(Reward.item("copper_gear", 3).plusShards(2))))));
        assertLooks("\n" + prefix + "{a}&lKUPLJENO\n{a}| &fEnchant: {a}Magnet za novčiće II\n{a}| &fKrune: {a}-1.250\n{a}| &fKrhotine: {a}-10\n",
                hr.message(hr.lore("msg.bought", Map.of("what", hr.enchant(EnchantId.COIN_MAGNET, 2), "cost", hr.rows("-", 1250, 10, Map.of())))));
        assertLooks("\n" + prefix + "{a}&lOBIJANJE SEFA\n{a}| &fPretinci: {a}2/3\n{a}| &fKrune: {a}+180\n",
                hr.message(hr.lore("msg.safe-result", Map.of("done", 2, "total", 3, "reward", hr.rows(Reward.crowns(180))))));
    }

    @Test
    void actionBarHasTheSameLookWithoutPrefix() {
        assertLooks("{a}Obijanje sefa | &fBrojčanici: {a}2/3 | 4 s", hr.text("puzzle.safecracker.bar", Map.of("done", 2, "total", 3, "seconds", 4)));
        assertLooks("{a}Precizno! | +150 Kruna", hr.join(List.of(hr.text("bar.precise"), hr.gain(hr.crowns(150)))));
    }

    private static final Pattern CHAT = Pattern.compile("(msg|pack|help|admin)\\..*");
    /** Rows that the code puts into a block, so no prefix stands before them. */
    private static final Pattern ROW = Pattern.compile("msg\\.(row|sold-many)|admin\\.island-line");
    private static final Pattern BAR = Pattern.compile("bar\\..*|.*\\.bar");

    /** Values as long as the game produces them. Player names are as wide as Minecraft allows. */
    private List<Map<String, Object>> cases(Voice voice, String key) {
        List<Map<String, Object>> cases = new ArrayList<>();
        switch (key) {
            case "gui.sell.all.item" -> balance.items.values().forEach(i -> {
                int count = i.category().equals("material") ? 1_234 : 9;
                cases.add(Map.of("item", voice.raw("items." + i.id()), "count", count, "total", i.value() * count));
            });
            case "gui.price.met", "gui.price.unmet" -> {
                Map<String, Integer> needs = new HashMap<>(Map.of("currency.crowns.name", 15_000, "currency.shards.name", 1_000));
                balance.parts.values().forEach(p -> p.items().forEach((id, n) -> needs.put("items." + id, n)));
                balance.tiers.forEach(t -> t.items().forEach((id, n) -> needs.put("items." + id, n)));
                needs.forEach((what, n) -> cases.add(Map.of("what", voice.raw(what), "have", voice.number(n - 1), "need", voice.number(n))));
            }
            case "gui.enchants.name", "gui.confirm.buy.lore", "rod.enchant" -> {
                for (EnchantId id : EnchantId.values()) {
                    String name = voice.raw("enchants." + id.id + ".name");
                    cases.add(Map.of("enchant", name, "name", name, "level", "III", "max", "III"));
                }
            }
            case "gui.enchants.effect" -> cases.add(Map.of("level", "III → IV"));
            case "msg.row" -> balance.items.keySet().forEach(id -> cases.add(Map.of("what", voice.raw("items." + id), "amount", "+1.234")));
            default -> {
                Map<String, Object> args = new HashMap<>();
                boolean puzzle = key.startsWith("puzzle.");
                Map<String, Integer> all = new HashMap<>();
                balance.items.keySet().forEach(id -> all.put(id, 1_234));
                for (String p : placeholders(voice.lines().get(key))) {
                    args.put(p, switch (p) {
                        case "player", "island", "owner", "members", "world", "name" -> "W".repeat(16);
                        case "region", "area" -> "-1234 -64 -1234 → -1234 319 -1234";
                        case "dock", "place" -> "-1234 100 -1234";
                        case "usage" -> "/vf admin dock set " + "w".repeat(16);
                        case "path" -> "backups/2026-12-30_12-00-00-json";
                        case "cost", "items" -> voice.rows("-", 15_000, 1_000, all);
                        case "missing" -> voice.amounts(15_000, 1_000, Map.of());
                        case "strip" -> "▬".repeat(15);
                        case "base", "bonus", "low", "high" -> voice.crowns(1_234);
                        case "key" -> "F";
                        case "multiplier" -> new BigDecimal("1.75");
                        case "loss", "distance" -> 0.35;
                        case "item", "part", "what" -> voice.item("s1_star_lantern");
                        case "enchant" -> voice.enchant(EnchantId.TIME_CAPSULE);
                        case "price", "value", "amount" -> voice.crowns(puzzle ? 1_234 : 1_234_567);
                        case "rate" -> key.contains("upgrade") ? voice.change(balance.tiers.get(0).crownsPerHour(), balance.tiers.get(1).crownsPerHour()) : voice.crowns(1_000);
                        case "total" -> key.startsWith("gui.sell") ? voice.crowns(1_234_567) : (Object) (puzzle ? 9 : 2_500);
                        case "category" -> voice.raw("category.season1");
                        case "rarity" -> voice.text("rarity.common");
                        case "state" -> voice.text("state.off");
                        case "reward" -> !CHAT.matcher(key).matches() ? voice.items("motor_part", 1) : voice.lines().get(key).size() > 1
                                ? voice.rows(new Reward(15_000, 1_000, all)) : voice.gains(key.equals("msg.collected") ? Reward.crowns(15_000) : Reward.item("s1_star_lantern", 1));
                        case "arrows" -> "↑ → ↓";
                        case "risk" -> 0.333;
                        default -> puzzle || CHAT.matcher(key).matches() ? 999 : 12_345;
                    });
                }
                cases.add(args);
            }
        }
        return cases;
    }

    /** Width in the default Minecraft font, checked against the glyphs of the 26.4.1 client. */
    /** The action bar is centred, so a text of another width would move the timing strip while the player aims. */
    @Test
    void timingStripStaysInPlace() {
        for (Voice voice : List.of(hr, en)) {
            int before = width(split(voice.text("bar.bite", Map.of("strip", ""))).getFirst());
            int now = width(split(voice.text("bar.bite-now", Map.of("strip", ""))).getFirst());
            assertTrue(Math.abs(before - now) <= 1, voice.code + ": " + before + " and " + now);
        }
    }

    private static int width(List<String> line) {
        int width = 0;
        for (String cell : line) {
            int c = cell.codePointAt(0);
            width += "!',.:;i|·".indexOf(c) >= 0 ? 2 : "`l".indexOf(c) >= 0 ? 3 : " \"()*I[]t{}".indexOf(c) >= 0 ? 4 : "<>fk".indexOf(c) >= 0 ? 5
                    : "@~đĐ«»✔✘".indexOf(c) >= 0 ? 7 : "→←…".indexOf(c) >= 0 ? 8 : "❗▬█✖".indexOf(c) >= 0 ? 9 : 6;
            if (cell.endsWith("|bold")) width++;
        }
        return width;
    }

    private static List<List<String>> split(Component text) {
        List<List<String>> lines = new ArrayList<>(List.of(new ArrayList<>()));
        for (String cell : cells(text)) {
            if (cell.equals("\n")) lines.add(new ArrayList<>());
            else lines.getLast().add(cell);
        }
        return lines;
    }

    /** Windows, lore, chat, action bar and holograms share four colours, and no line is so long that Minecraft wraps it. */
    @Test
    void everythingUsesTheSameFourColoursAndNoLineWraps() {
        Set<String> wide = new TreeSet<>();
        Set<String> colours = new TreeSet<>();
        for (Voice voice : List.of(hr, en)) {
            voice.lines().forEach((key, lines) -> {
                List<Component> rendered = new ArrayList<>();
                if (key.matches("enchants\\..*\\.effect")) {
                    var e = balance.enchant(EnchantId.byId(key.split("\\.")[1]).orElseThrow());
                    for (int level = 1; level <= e.maxLevel; level++) rendered.addAll(voice.effect(e, level, Math.min(level + 1, e.maxLevel)));
                } else if (CHAT.matcher(key).matches() && !ROW.matcher(key).matches()) {
                    cases(voice, key).forEach(args -> rendered.add(voice.message(voice.lore(key, args))));
                } else {
                    cases(voice, key).forEach(args -> rendered.addAll(voice.lore(key, args)));
                }
                // The closed chat shows ten lines: the title, eight rows and the empty line below. Prices and rewards take up to four.
                int height = lines.stream().mapToInt(line -> line.matches("<(reward|cost|items)>") ? 4 : 1).sum();
                assertTrue(height <= 9 || !CHAT.matcher(key).matches(), key + " hides its own title");
                int limit = CHAT.matcher(key).matches() || BAR.matcher(key).matches() ? 320 : key.equals("hologram") ? 400 : 170;
                for (Component text : rendered) {
                    for (List<String> line : split(text)) {
                        for (String cell : line) if (cell.contains("|")) colours.add(cell.split("\\|", -1)[cell.startsWith("|") ? 2 : 1]);
                        if (width(line) > limit && !key.equals("pack.prompt")) {
                            wide.add(voice.code + " " + key + " " + width(line) + ": " + line.stream().map(c -> c.substring(0, c.offsetByCodePoints(0, 1))).collect(java.util.stream.Collectors.joining()));
                        }
                    }
                }
            });
        }
        assertEquals(Set.of("#A879FF", "white", "gray", "red"), colours);
        assertEquals(Set.of(), wide);
        assertEquals(List.of(), warnings);
    }

    @Test
    void coloursComeFromTheThemeAndThePrefixFollowsTheAccent() {
        var yaml = TestFiles.yaml("theme.yml");
        yaml.set("colors.accent", "&#123456");
        yaml.set("colors.alert", "&4");
        Voice voice = voice("hr", new Theme(yaml));
        assertLooks("&4✘ &fKrune: &43/5", voice.lore("gui.price.unmet", Map.of("what", "Krune", "have", "3", "need", "5")).getFirst());
        assertLooks("&#123456&lFISHING &7» &fJezik je promijenjen na &#123456hrvatski&f.", voice.message(voice.lore("msg.language", Map.of())));
        yaml.set("colors.accent", "purple");
        assertThrows(IllegalArgumentException.class, () -> new Theme(yaml));
    }

    @Test
    void hologramIsCentredTextWithAFrame() {
        List<Component> lines = hr.lore("hologram", Map.of("player", "Ribar", "crowns", 12_450L, "shards", 340L, "catches", 128L));
        assertEquals(List.of("· VOID PECANJE ·", "Bok, Ribar!", "", "◆ Krune » 12.450", "★ Krhotine » 340", "🎣 Ulova » 128", "", "» Upiši /vf za izbornik"),
                lines.subList(1, lines.size() - 1).stream().map(TextTest::plain).toList());
        for (Component line : List.of(lines.getFirst(), lines.getLast())) assertTrue(plain(line).isBlank() && !plain(line).isEmpty());
    }

    @Test
    void upgradesShowWhatChanges() {
        Voice voice = hr;
        assertEquals("15% → 20%", plain(voice.change(0.15, 0.2)));
        assertEquals("10", plain(voice.change(new BigDecimal("10.0"), BigDecimal.TEN)));
        assertEquals(List.of("a", "", "b", "c"), Voice.blocks(List.of(), List.of(Component.text("a")), List.of(), List.of(Component.text("b"), Component.text("c")))
                .stream().map(TextTest::plain).toList());
    }

    @Test
    void onlyTheTemplateIsCheckedForPlaceholders() {
        hr.text("admin.reload-failed", Map.of("reason", "expected ',' but got <eof>"));
        assertEquals(List.of(), warnings);
        hr.text("admin.reload-failed");
        assertEquals(List.of("Unfilled placeholder in hr admin.reload-failed: <reason>"), warnings);
    }

    @Test
    void prefixComesFromTheThemeForBothLanguagesAndNeverRepeatsOrLeaksBold() {
        var yaml = TestFiles.yaml("theme.yml");
        yaml.set("prefix", "&4&lTEST &8> &r");
        Theme other = new Theme(yaml);
        for (Voice voice : List.of(voice("hr", other), voice("en", other))) {
            Component message = voice.message(voice.lore("msg.locked", Map.of()));
            assertTrue(plain(message).startsWith("TEST > "));
            assertEquals(4, cells(message).stream().filter(c -> c.endsWith("|bold")).count());
        }
        for (Voice voice : List.of(hr, en)) voice.lines().forEach((key, lines) -> lines.forEach(l -> assertFalse(l.contains(">FISHING<") || l.contains("FISHING »"), key)));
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
        Pattern literal = Pattern.compile("\"((?:msg|bar|gui|admin|pack|help|puzzle|word|rod|rarity|state|winch|currency|category)\\.[a-z0-9_.-]*[a-z0-9])\"");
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
        assertEquals("| Vlasnik: <red>&cHaker", plain(hr.lore("rod.lore", Map.of("player", "<red>&cHaker")).getLast()));
    }
}
