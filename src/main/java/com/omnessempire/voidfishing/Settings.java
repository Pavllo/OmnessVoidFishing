package com.omnessempire.voidfishing;

import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;

/** Validated view of config.yml. */
public record Settings(String language, String storage, int autosaveSeconds, int depth, int areaRadius, double maxDistance,
                       boolean textures, boolean animations, boolean particles, boolean reducedDensity,
                       double particleDistance, int particleLimit, boolean hologram, double hologramHeight,
                       String packUrl, String packSha1, boolean packIncluded) {
    private static final Pattern SHA1 = Pattern.compile("[0-9a-fA-F]{40}");

    public static Settings read(ConfigurationSection c) {
        String language = c.getString("language", "hr");
        return new Settings(language.equals("en") ? "en" : "hr", c.getString("storage.type", "json"),
                Math.max(5, c.getInt("storage.autosave-seconds", 60)),
                Math.clamp(c.getInt("fishing.depth", 10), 3, 24), Math.clamp(c.getInt("fishing.area-radius", 24), 4, 64),
                Math.clamp(c.getDouble("fishing.max-distance", 30), 8, 30),
                c.getBoolean("visuals.custom-textures"), c.getBoolean("visuals.custom-animations"), c.getBoolean("visuals.particles", true),
                "reduced".equals(c.getString("visuals.particle-density")), Math.clamp(c.getDouble("visuals.particle-distance", 24), 4, 64),
                Math.clamp(c.getInt("visuals.particle-limit", 120), 10, 1000),
                c.getBoolean("hologram.enabled", true), Math.clamp(c.getDouble("hologram.height", 2.6), 0, 20),
                c.getString("resource-pack.url", "").strip(), c.getString("resource-pack.sha1", "").strip(), c.getBoolean("resource-pack.included-in-server-pack"));
    }

    public boolean needsPack() {
        return textures || animations;
    }

    /** The first thing that stops the pack from being delivered, as a language key, or null. */
    public String packProblem() {
        if (packIncluded) return null;
        if (packUrl.isEmpty()) return "pack.no-url";
        if (!packUrl.startsWith("https://") && !packUrl.startsWith("http://")) return "pack.bad-url";
        if (!SHA1.matcher(packSha1).matches()) return "pack.no-sha1";
        return null;
    }
}
