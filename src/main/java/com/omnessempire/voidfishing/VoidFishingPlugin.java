package com.omnessempire.voidfishing;

import com.omnessempire.voidfishing.command.VoidFishingCommand;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.Loot;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.game.Effects;
import com.omnessempire.voidfishing.game.Fishing;
import com.omnessempire.voidfishing.game.Holograms;
import com.omnessempire.voidfishing.game.Islands;
import com.omnessempire.voidfishing.game.Messages;
import com.omnessempire.voidfishing.game.Players;
import com.omnessempire.voidfishing.game.Rods;
import com.omnessempire.voidfishing.game.Visuals;
import com.omnessempire.voidfishing.gui.Icons;
import com.omnessempire.voidfishing.gui.Menus;
import com.omnessempire.voidfishing.storage.DataStore;
import com.omnessempire.voidfishing.text.Theme;
import com.omnessempire.voidfishing.text.Voice;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class VoidFishingPlugin extends JavaPlugin {
    public static final List<String> LANGUAGES = List.of("hr", "en");

    private Settings settings;
    private Balance balance;
    private Economy economy;
    private Loot loot;
    private Messages messages;
    private DataStore store;
    private Players players;
    private Islands islands;
    private Rods rods;
    private Visuals visuals;
    private Effects effects;
    private Fishing fishing;
    private Holograms holograms;
    private Menus menus;
    private Icons menuIcons;
    private BukkitTask autosave;

    @Override
    public void onEnable() {
        try {
            loadFiles();
            store = new DataStore(getDataPath().resolve("data"), getDataPath().resolve("backups"), settings.storage(), getLogger());
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            getLogger().log(Level.SEVERE, "OmnessVoidFishing cannot start: " + e.getMessage(), e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        players = new Players(this);
        islands = new Islands(this);
        rods = new Rods(this);
        visuals = new Visuals(this);
        effects = new Effects(this);
        fishing = new Fishing(this);
        holograms = new Holograms(this);
        menus = new Menus(this);
        menuIcons = new Icons(this);
        for (Listener listener : List.of(players, rods, visuals, fishing, holograms, menus)) getServer().getPluginManager().registerEvents(listener, this);
        registerCommand("voidfishing", "Void fishing", List.of("vf"), new VoidFishingCommand(this));
        getServer().getScheduler().runTaskTimer(this, () -> {
            fishing.tick();
            menus.tick();
            effects.tick();
        }, 1, 1);
        getServer().getScheduler().runTaskTimer(this, islands::produce, 20, 20);
        getServer().getScheduler().runTaskTimer(this, holograms::tick, 10, 10);
        scheduleAutosave();
        getServer().getOnlinePlayers().forEach(players::load);
    }

    @Override
    public void onDisable() {
        if (store == null) return;
        if (menus != null) {
            menus.shutdown();
            fishing.shutdown();
            holograms.shutdown();
            players.saveAll();
            islands.saveDirty();
        }
        store.close();
    }

    /** Reads and validates every YAML file first; nothing is replaced if one of them is wrong. */
    private void loadFiles() throws IOException, InvalidConfigurationException {
        for (String name : List.of("config.yml", "theme.yml", "balance.yml", "lang/hr.yml", "lang/en.yml")) {
            if (!new File(getDataFolder(), name).exists()) saveResource(name, false);
        }
        // reloadConfig() swallows syntax errors and falls back to defaults, so the file is read strictly first.
        Settings nextSettings = Settings.read(yaml("config.yml"));
        Balance nextBalance = new Balance(yaml("balance.yml"));
        Theme theme = new Theme(yaml("theme.yml"));
        Map<String, Voice> voices = new HashMap<>();
        for (String code : LANGUAGES) {
            String name = "lang/" + code + ".yml";
            // Texts added by an update come from the JAR until the administrator adds them to the file.
            YamlConfiguration bundled = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource(name), StandardCharsets.UTF_8));
            voices.put(code, new Voice(code, yaml(name), bundled, theme, getLogger()));
        }
        reloadConfig();
        settings = nextSettings;
        balance = nextBalance;
        economy = new Economy(balance);
        loot = new Loot(balance, new java.util.Random());
        messages = new Messages(this, voices);
    }

    private YamlConfiguration yaml(String name) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(new File(getDataFolder(), name));
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(name + ": " + e.getMessage(), e);
        }
        return yaml;
    }

    private void scheduleAutosave() {
        if (autosave != null) autosave.cancel();
        long period = settings.autosaveSeconds() * 20L;
        autosave = getServer().getScheduler().runTaskTimer(this, () -> {
            players.saveDirty();
            islands.saveDirty();
        }, period, period);
    }

    /** @return null on success, otherwise the reason; the old configuration then stays in use */
    public String reload() {
        try {
            menus.shutdown();
            loadFiles();
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            getLogger().log(Level.WARNING, "Reload failed", e);
            return e.getMessage();
        }
        scheduleAutosave();
        visuals.apply();
        return null;
    }

    public void setVisuals(boolean full) {
        getConfig().set("visuals.custom-textures", full);
        getConfig().set("visuals.custom-animations", full);
        getConfig().set("visuals.particles", true);
        saveConfig();
        settings = Settings.read(getConfig());
        visuals.apply();
        getServer().getOnlinePlayers().forEach(menus::redraw);
    }

    public void rememberStorageType(String type) {
        getConfig().set("storage.type", type);
        saveConfig();
        settings = Settings.read(getConfig());
    }

    public void setLanguage(Player player, PlayerData data, String language) {
        data.lang = language;
        players.save(data);
        rods.refresh(player);
        messages.chat(player, "msg.language");
    }

    /** Runs on the main thread in the next tick, or not at all once the plugin is disabled. */
    public void sync(Runnable task) {
        if (isEnabled()) getServer().getScheduler().runTask(this, task);
    }

    /** Monotonic milliseconds, unaffected by clock changes. */
    public long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public Path dataPath() {
        return getDataPath();
    }

    public Settings settings() { return settings; }
    public Balance balance() { return balance; }
    public Economy economy() { return economy; }
    public Loot loot() { return loot; }
    public Messages messages() { return messages; }
    public DataStore store() { return store; }
    public Players players() { return players; }
    public Islands islands() { return islands; }
    public Rods rods() { return rods; }
    public Visuals visuals() { return visuals; }
    public Effects effects() { return effects; }
    public Fishing fishing() { return fishing; }
    public Holograms holograms() { return holograms; }
    public Menus menus() { return menus; }
    public Icons menuIcons() { return menuIcons; }
}
