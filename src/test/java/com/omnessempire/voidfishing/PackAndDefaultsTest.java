package com.omnessempire.voidfishing;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.sim.EconomySimulation;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class PackAndDefaultsTest {
    @Test
    void freshInstallDefaults() {
        var config = TestFiles.yaml("config.yml");
        assertEquals("json", config.getString("storage.type"));
        assertFalse(config.getBoolean("visuals.custom-textures", true));
        assertFalse(config.getBoolean("visuals.custom-animations", true));
        assertTrue(config.getBoolean("visuals.particles"));
        assertEquals("normal", config.getString("visuals.particle-density"));
        Settings s = Settings.read(config);
        assertEquals("hr", s.language());
        assertFalse(s.needsPack(), "no pack may be offered");
        assertEquals("pack.no-url", s.packProblem());
        assertTrue(s.hologram());
        assertEquals("&lFISHING &7» &r", TestFiles.yaml("theme.yml").getString("prefix"));
    }

    @Test
    void packDeliveryIsValidated() {
        var config = TestFiles.yaml("config.yml");
        config.set("resource-pack.url", "ftp://x");
        assertEquals("pack.bad-url", Settings.read(config).packProblem());
        config.set("resource-pack.url", "https://example.com/pack.zip");
        assertEquals("pack.no-sha1", Settings.read(config).packProblem());
        config.set("resource-pack.sha1", "a".repeat(40));
        assertNull(Settings.read(config).packProblem());
    }

    @Test
    void everyReferenceInsideThePackResolves() throws Exception {
        Map<String, byte[]> files = new HashMap<>();
        try (ZipFile zip = new ZipFile(System.getProperty("pack.zip"))) {
            for (var e : java.util.Collections.list(zip.entries())) {
                if (!e.isDirectory()) files.put(e.getName(), zip.getInputStream(e).readAllBytes());
            }
        }
        var meta = json(files, "pack.mcmeta").getAsJsonObject().getAsJsonObject("pack");
        assertEquals(104, meta.getAsJsonArray("min_format").get(0).getAsInt());
        assertEquals(104, meta.get("max_format").getAsInt());
        for (EnchantId id : EnchantId.values()) {
            byte[] icon = files.get("assets/omnessvoidfishing/textures/item/enchant/" + id.id + ".png");
            assertNotNull(icon, id.id);
            assertArrayEquals(java.nio.file.Files.readAllBytes(java.nio.file.Path.of("gui_64", id.id + ".png")), icon);
            assertNotNull(files.get("assets/omnessvoidfishing/items/enchant/" + id.id + ".json"));
            assertNotNull(files.get("assets/omnessvoidfishing/items/enchant_animated/" + id.id + ".json"));
        }
        for (String name : files.keySet()) {
            assertEquals(name.toLowerCase(java.util.Locale.ROOT), name);
            assertFalse(name.contains(".DS_Store"));
            if (name.endsWith(".png")) {
                var image = ImageIO.read(new ByteArrayInputStream(files.get(name)));
                assertTrue(image.getHeight() % image.getWidth() == 0 && image.getColorModel().hasAlpha(), name);
            }
            if (name.endsWith(".json")) references(files, name, json(files, name), null);
        }
    }

    private static JsonElement json(Map<String, byte[]> files, String name) {
        return JsonParser.parseString(new String(files.get(name), StandardCharsets.UTF_8));
    }

    private static void references(Map<String, byte[]> files, String file, JsonElement at, String key) {
        if (at.isJsonObject()) at.getAsJsonObject().asMap().forEach((k, v) -> references(files, file, v, k));
        else if (at.isJsonArray()) at.getAsJsonArray().forEach(v -> references(files, file, v, key));
        else if (at.getAsJsonPrimitive().isString() && at.getAsString().startsWith("omnessvoidfishing:")) {
            String path = at.getAsString().substring("omnessvoidfishing:".length());
            boolean texture = key.startsWith("layer");
            assertTrue(files.containsKey("assets/omnessvoidfishing/" + (texture ? "textures/" + path + ".png" : "models/" + path + ".json")), file + " -> " + at);
        }
    }

    @Test
    void economyMeetsItsTargets() {
        var runs = new EconomySimulation(TestFiles.balance(), TestFiles.yaml("balance.yml").getConfigurationSection("simulation")).runAll();
        double[] first = runs.stream().mapToDouble(r -> r.firstEnchant() * 60).sorted().toArray();
        double[] winch = runs.stream().mapToDouble(EconomySimulation.Run::winch).sorted().toArray();
        double[] hourly = runs.stream().mapToDouble(EconomySimulation.Run::crownsPerHour).sorted().toArray();
        int mid = runs.size() / 2;
        assertTrue(first[mid] >= 10 && first[mid] <= 20, "first enchant " + first[mid]);
        assertTrue(winch[mid] >= 5 && winch[mid] <= 7, "winch " + winch[mid]);
        assertEquals(0.10, TestFiles.balance().tiers.getFirst().crownsPerHour() / hourly[mid], 0.015);
    }
}
