package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Balance;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.Loot;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import com.omnessempire.voidfishing.core.puzzle.Puzzles;
import com.omnessempire.voidfishing.text.Voice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Casting into the void: one session per player, from the throw to the booked reward. */
public final class Fishing implements Listener {
    private enum Phase { FLYING, WAITING, BITE }

    private static final class Session {
        final Player player;
        final FishHook hook;
        Phase phase = Phase.FLYING;
        Location last;
        TextDisplay anchor;
        Loot.Catch hooked;
        boolean treasure;
        long biteAt;

        Session(Player player, FishHook hook) {
            this.player = player;
            this.hook = hook;
            this.last = hook.getLocation();
        }
    }

    /** The X left by a solved treasure map, shown only to its owner. */
    private static final class Target {
        final Location at;
        final int level;
        final long expiresAt;
        final TextDisplay mark;
        int attempts;

        Target(Location at, int level, int attempts, long expiresAt, TextDisplay mark) {
            this.at = at;
            this.level = level;
            this.attempts = attempts;
            this.expiresAt = expiresAt;
            this.mark = mark;
        }
    }

    private static final long RECAST_DELAY_MS = 350;
    private static final int BAR_LENGTH = 15;
    /** Text sizes of the marker above the hook. The bite sign must be readable from the dock, 10 or more blocks away. */
    private static final float WAIT_SCALE = 2f;
    private static final float BITE_SCALE = 5f;

    private final VoidFishingPlugin plugin;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Target> targets = new HashMap<>();
    private final Map<UUID, Long> nextCast = new HashMap<>();
    /** Administrator test aid: the next hooked catch of this player is this special. */
    private final Map<UUID, EnchantId> forced = new HashMap<>();
    private int tick;

    public Fishing(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    public void force(Player player, EnchantId special) {
        forced.put(player.getUniqueId(), special);
    }

    public boolean isFishing(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    /** Hook position of a bite in progress; used by administrators' checks and tests. */
    public String phase(Player player) {
        Session s = sessions.get(player.getUniqueId());
        return s == null ? "NONE" : s.phase.name();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (event.getState() == PlayerFishEvent.State.FISHING) {
            onCast(event, player);
            return;
        }
        Session session = sessions.get(player.getUniqueId());
        if (session == null || !session.hook.equals(event.getHook())) return;
        if (session.phase == Phase.FLYING) {
            // Not in the void yet: blocks, mobs and water keep their vanilla result.
            if (event.getState() != PlayerFishEvent.State.BITE && event.getState() != PlayerFishEvent.State.LURED) sessions.remove(player.getUniqueId());
            return;
        }
        event.setCancelled(true);
        reel(session);
    }

    private void onCast(PlayerFishEvent event, Player player) {
        EquipmentSlot hand = event.getHand() == null ? EquipmentSlot.HAND : event.getHand();
        ItemStack item = player.getInventory().getItem(hand);
        switch (plugin.rods().check(player, item)) {
            case NOT_A_ROD -> {
                return;
            }
            case FOREIGN -> {
                event.setCancelled(true);
                plugin.messages().chat(player, "msg.rod-foreign");
                return;
            }
            case REPLACED -> {
                event.setCancelled(true);
                player.getInventory().setItem(hand, null);
                plugin.messages().chat(player, "msg.rod-replaced");
                return;
            }
            case VALID -> { }
        }
        if (plugin.players().require(player) == null || plugin.now() < nextCast.getOrDefault(player.getUniqueId(), 0L)) {
            event.setCancelled(true);
            return;
        }
        end(player);
        sessions.put(player.getUniqueId(), new Session(player, event.getHook()));
    }

    public void tick() {
        tick++;
        for (Session session : List.copyOf(sessions.values())) {
            if (sessions.get(session.player.getUniqueId()) == session) tick(session);
        }
        if (tick % 5 == 0) tickTargets();
    }

    private void tick(Session s) {
        Player player = s.player;
        if (s.phase == Phase.FLYING) {
            fly(s);
            return;
        }
        double reach = plugin.settings().maxDistance();
        if (!s.hook.isValid() || !s.anchor.isValid() || player.isDead() || player.getWorld() != s.hook.getWorld()
                || player.getLocation().distanceSquared(s.anchor.getLocation()) > reach * reach || !plugin.rods().holds(player)) {
            interrupt(player, "bar.line-broken");
            return;
        }
        long now = plugin.now();
        if (s.phase == Phase.WAITING) {
            if (now >= s.biteAt) bite(s);
            else if (tick % 10 == 0) plugin.messages().bar(player, "bar.waiting", Map.of());
            return;
        }
        if (now - s.biteAt > plugin.balance().reelWindowMs) {
            PlayerData data = plugin.players().get(player);
            if (data != null) data.combo = 0;
            interrupt(player, "bar.too-late");
        } else if (tick % 2 == 0) {
            showBite(s, now - s.biteAt);
        }
    }

    private void fly(Session s) {
        Player player = s.player;
        if (!s.hook.isValid() || !player.isOnline()) {
            sessions.remove(player.getUniqueId());
            return;
        }
        if (s.hook.getState() != FishHook.HookState.UNHOOKED || s.hook.isOnGround() || s.hook.isInWater()) return;
        Location at = s.hook.getLocation();
        Location before = s.last;
        s.last = at;
        IslandData island = plugin.islands().fishingAt(at);
        if (island == null) return;

        Target target = targets.get(player.getUniqueId());
        if (target != null && target.at.getWorld() == at.getWorld() && before.getY() > target.at.getY() && at.getY() <= target.at.getY()) {
            double share = (before.getY() - target.at.getY()) / (before.getY() - at.getY());
            Location crossing = before.clone().add(at.toVector().subtract(before.toVector()).multiply(share));
            double off = Math.hypot(crossing.getX() - target.at.getX(), crossing.getZ() - target.at.getZ());
            target.attempts--;
            if (off <= plugin.balance().enchant(EnchantId.TREASURE_MAP).value("radius", target.level)) {
                s.treasure = true;
                hold(s, target.at.clone(), 900);
                return;
            }
            plugin.messages().chat(player, "msg.treasure-missed",
                    Map.of("distance", BigDecimal.valueOf(off).setScale(1, java.math.RoundingMode.HALF_UP), "attempts", target.attempts));
            if (target.attempts <= 0) removeTarget(player.getUniqueId());
        }

        World world = at.getWorld();
        double holdY = Math.max(island.dock[1] - plugin.settings().depth(), world.getMinHeight() - 40.0);
        if (at.getY() > holdY || at.getY() < island.fishingArea.minY()) return;
        if (!island.publicDock && !island.isMember(player.getUniqueId()) && !player.hasPermission("omnessvoidfishing.admin")) {
            sessions.remove(player.getUniqueId());
            s.hook.remove();
            plugin.messages().chat(player, "msg.not-your-dock");
            return;
        }
        double reach = plugin.settings().maxDistance() - 1;
        Location stop = new Location(world, at.getX(), Math.max(at.getY(), holdY), at.getZ());
        if (player.getLocation().distanceSquared(stop) > reach * reach) {
            sessions.remove(player.getUniqueId());
            s.hook.remove();
            plugin.messages().bar(player, "bar.too-far", Map.of());
            return;
        }
        Balance b = plugin.balance();
        hold(s, stop, ThreadLocalRandom.current().nextInt(b.biteMinMs, b.biteMaxMs + 1));
    }

    /**
     * Stops the hook by attaching it to a display entity. The hooked entity is synchronised, so the client pins the
     * bobber and the line to the same spot instead of simulating a fall.
     */
    private void hold(Session s, Location at, int delayMs) {
        PlayerData data = plugin.players().get(s.player);
        if (data == null) {
            sessions.remove(s.player.getUniqueId());
            s.hook.remove();
            return;
        }
        at.setYaw(0);
        at.setPitch(0);
        s.anchor = marker(at, plugin.messages().voice(s.player).styled("gain", "◆"), WAIT_SCALE, null);
        s.hook.setHookedEntity(s.anchor);
        s.phase = Phase.WAITING;
        s.biteAt = plugin.now() + delayMs;
        if (!s.treasure) {
            EnchantId special = forced.remove(s.player.getUniqueId());
            s.hooked = new Loot.Catch(special != null ? Loot.Outcome.ofSpecial(special) : plugin.loot().roll(data));
        }
        plugin.effects().cast(rodTip(s.player), at);
    }

    private static Location rodTip(Player player) {
        Location eye = player.getEyeLocation();
        return eye.add(eye.getDirection().multiply(0.8)).subtract(0, 0.2, 0);
    }

    private TextDisplay marker(Location at, Component text, float scale, Player onlyFor) {
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setBackgroundColor(Color.fromARGB(0));
            d.setSeeThrough(true);
            d.setShadowed(true);
            d.text(text);
            d.setTransformation(scaled(scale));
            if (onlyFor != null) {
                d.setVisibleByDefault(false);
                onlyFor.showEntity(plugin, d);
            }
        });
    }

    private static Transformation scaled(float scale) {
        return new Transformation(new Vector3f(0, 0.1f, 0), new AxisAngle4f(), new Vector3f(scale), new AxisAngle4f());
    }

    private void bite(Session s) {
        s.phase = Phase.BITE;
        s.biteAt = plugin.now();
        Voice voice = plugin.messages().voice(s.player);
        s.anchor.text(voice.styled("num", "❗"));
        s.anchor.setTransformation(scaled(BITE_SCALE));
        Location at = s.anchor.getLocation();
        if (s.treasure) {
            plugin.effects().rare(at);
        } else if (s.hooked.outcome.special() != null) {
            plugin.effects().rare(at);
            if (s.hooked.outcome.special() == EnchantId.CIRCUIT_HOOK) plugin.effects().circuit(at, rodTip(s.player));
        }
        plugin.effects().sound(s.player, Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.2f);
        plugin.rods().pose(s.player, Rods.Pose.PULL);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (sessions.get(s.player.getUniqueId()) == s) plugin.rods().pose(s.player, Rods.Pose.TAUT);
        }, 3);
        showBite(s, 0);
    }

    /** The timing strip: full segments are the precise zone. There the mark is a white segment, as a narrower sign would shift the centred strip. */
    private void showBite(Session s, long since) {
        PlayerData data = plugin.players().get(s.player);
        if (data == null) return;
        Balance b = plugin.balance();
        Voice voice = plugin.messages().voice(s.player);
        TextComponent.Builder strip = Component.text();
        double segment = b.reelWindowMs / (double) BAR_LENGTH;
        int cursor = Math.min(BAR_LENGTH - 1, (int) (since / segment));
        for (int i = 0; i < BAR_LENGTH; i++) {
            boolean zone = plugin.loot().isPrecise(data, (long) ((i + 0.5) * segment));
            strip.append(voice.styled(i == cursor ? "text" : zone ? "ok" : "muted", zone ? "█" : i == cursor ? "◆" : "▬"));
        }
        List<Component> parts = new ArrayList<>();
        parts.add(voice.text(plugin.loot().isPrecise(data, since) ? "bar.bite-now" : "bar.bite", Map.of("strip", strip.build())));
        if (data.level(EnchantId.COMBO_REEL) > 0) parts.add(voice.text("bar.combo", Map.of("done", data.combo, "total", 5)));
        if (s.treasure) {
            parts.add(voice.text("bar.treasure"));
        } else if (s.hooked.outcome.special() != null) {
            parts.add(voice.styled("item", voice.raw("enchants." + s.hooked.outcome.special().id + ".drop")));
        } else if (data.level(EnchantId.APPRAISER) > 0) {
            long[] range = plugin.loot().estimate(data, s.hooked.outcome);
            parts.add(range[0] == range[1] ? voice.text("bar.appraise-exact", Map.of("value", voice.crowns(range[0])))
                    : voice.text("bar.appraise", Map.of("low", range[0], "high", voice.crowns(range[1]))));
            if (s.hooked.canGoDeeper()) {
                Balance.Enchant e = b.enchant(EnchantId.APPRAISER);
                int level = data.level(EnchantId.APPRAISER);
                parts.add(voice.text("bar.deeper", Map.of("key", Component.keybind("key.swapOffhand", voice.styled("num", "").style()),
                        "multiplier", BigDecimal.valueOf(e.value("multiplier", level)), "loss", e.value("loss", level))));
            }
        }
        s.player.sendActionBar(voice.join(parts));
    }

    /** Appraiser: the swap-hands key lets the catch sink once. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        Session s = sessions.get(player.getUniqueId());
        PlayerData data = plugin.players().get(player);
        if (s == null || s.phase == Phase.FLYING || data == null || data.level(EnchantId.APPRAISER) == 0) return;
        // Keep the rod where it is for the whole wait, so an early or late press never moves it.
        event.setCancelled(true);
        if (s.phase != Phase.BITE || s.treasure || !s.hooked.canGoDeeper()) return;
        if (!plugin.loot().goDeeper(data, s.hooked)) {
            data.combo = 0;
            plugin.players().touch(data);
            interrupt(player, "bar.deeper-lost");
            return;
        }
        s.phase = Phase.WAITING;
        s.biteAt = plugin.now() + 1200;
        s.anchor.text(plugin.messages().voice(player).styled("gain", "◆"));
        s.anchor.setTransformation(scaled(WAIT_SCALE));
        plugin.rods().pose(player, Rods.Pose.SLACK);
        plugin.messages().bar(player, "bar.deeper-ok", Map.of());
        plugin.effects().sound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.6f);
    }

    private void reel(Session s) {
        Player player = s.player;
        PlayerData data = plugin.players().get(player);
        if (data == null || s.phase == Phase.WAITING) {
            if (data != null) data.combo = 0;
            interrupt(player, "bar.too-early");
            return;
        }
        long since = plugin.now() - s.biteAt;
        Location at = s.anchor.getLocation();
        end(player);
        if (s.treasure) {
            Target target = targets.get(player.getUniqueId());
            if (target == null) return;
            removeTarget(player.getUniqueId());
            Reward reward = Puzzles.treasure(plugin.balance(), target.level);
            Economy.grant(data, reward);
            data.addStat("treasures");
            plugin.players().save(data);
            plugin.messages().chat(player, "msg.treasure-found", Map.of("reward", plugin.messages().voice(player).rows(reward)));
            plugin.effects().sound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.2f);
            return;
        }
        Loot.Result result = plugin.loot().resolve(data, s.hooked, plugin.loot().isPrecise(data, since));
        if (result == null) return;
        plugin.players().touch(data);
        announce(player, result, at);
        if (result.special() != null) plugin.sync(() -> plugin.menus().openChallenge(player, result.special()));
    }

    private void announce(Player player, Loot.Result r, Location at) {
        Voice voice = plugin.messages().voice(player);
        List<Component> parts = new ArrayList<>();
        if (r.precise()) parts.add(voice.text("bar.precise"));
        if (r.special() != null) {
            parts.add(voice.text("bar.special", Map.of("item", voice.styled("item", voice.raw("enchants." + r.special().id + ".drop")))));
        } else {
            parts.add(outcome(voice, r.outcome(), r.bonus()));
        }
        if (r.second() != null) parts.add(voice.text("bar.double", Map.of("reward", outcome(voice, r.second(), r.secondBonus()))));
        if (r.total().shards() > 0) parts.add(voice.gain(voice.shards(r.total().shards())));
        if (r.combo() > 0) parts.add(voice.text("bar.combo", Map.of("done", r.combo(), "total", 5)));
        player.sendActionBar(voice.join(parts));
        if (r.pouch() > 0) {
            plugin.messages().chat(player, "msg.pouch", Map.of("enchant", voice.enchant(EnchantId.COMBO_REEL), "reward", voice.rows(Reward.crowns(r.pouch()))));
        }
        if (r.bonus() + r.secondBonus() > 0) plugin.effects().magnet(at);
        plugin.effects().sound(player, r.precise() ? Sound.BLOCK_NOTE_BLOCK_BELL : Sound.ENTITY_EXPERIENCE_ORB_PICKUP, r.precise() ? 1.0f + r.combo() * 0.15f : 1f);
    }

    /** Money shows the base amount and the Coin Magnet share separately. */
    private static Component outcome(Voice voice, Loot.Outcome o, long bonus) {
        if (o.item() != null) return voice.gain(voice.items(o.item(), o.amount()));
        Component base = voice.gain(voice.crowns(o.money()));
        return bonus == 0 ? base : voice.text("bar.magnet", Map.of("base", base, "bonus", voice.gain(voice.num(bonus))));
    }

    // Treasure target

    public void placeTreasure(Player player, int level) {
        IslandData island = nearestDock(player);
        Location at = island == null ? null : targetSpot(island);
        if (at == null) {
            // Nowhere to put the X (dock was moved or built over): the solved map still has to pay.
            PlayerData data = plugin.players().get(player);
            Reward reward = Puzzles.treasure(plugin.balance(), level);
            Economy.grant(data, reward);
            plugin.players().save(data);
            plugin.messages().chat(player, "msg.treasure-found", Map.of("reward", plugin.messages().voice(player).rows(reward)));
            return;
        }
        removeTarget(player.getUniqueId());
        Balance.Enchant e = plugin.balance().enchant(EnchantId.TREASURE_MAP);
        TextDisplay mark = marker(at, plugin.messages().voice(player).styled("err", "✖"), 6f, player);
        targets.put(player.getUniqueId(), new Target(at, level, e.intValue("attempts", level), plugin.now() + e.intValue("target-ms", level), mark));
        plugin.messages().chat(player, "msg.treasure-placed", Map.of("attempts", e.intValue("attempts", level), "seconds", e.intValue("target-ms", level) / 1000));
    }

    private IslandData nearestDock(Player player) {
        IslandData best = null;
        double distance = 48 * 48;
        for (IslandData island : plugin.islands().all()) {
            if (island.dock == null || !island.world.equals(player.getWorld().getName())) continue;
            double d = player.getLocation().distanceSquared(new Location(player.getWorld(), island.dock[0], island.dock[1], island.dock[2]));
            if (d < distance) {
                distance = d;
                best = island;
            }
        }
        return best;
    }

    private Location targetSpot(IslandData island) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        World world = plugin.getServer().getWorld(island.world);
        for (int i = 0; i < 40; i++) {
            double angle = Math.toRadians(island.dockYaw + random.nextDouble(-35, 35));
            double distance = random.nextDouble(8, 13);
            Location at = new Location(world, island.dock[0] - Math.sin(angle) * distance, island.dock[1] - 4, island.dock[2] + Math.cos(angle) * distance);
            if (!island.fishingArea.containsColumn(at.getX(), at.getZ())) continue;
            boolean free = true;
            for (int y = 0; y <= 6 && free; y++) free = at.clone().add(0, y, 0).getBlock().isPassable();
            if (free) return at;
        }
        return null;
    }

    private void tickTargets() {
        long now = plugin.now();
        for (Map.Entry<UUID, Target> entry : List.copyOf(targets.entrySet())) {
            Target t = entry.getValue();
            Player player = plugin.getServer().getPlayer(entry.getKey());
            Session s = sessions.get(entry.getKey());
            boolean reeling = s != null && s.treasure;
            if (player == null || !reeling && (now > t.expiresAt || t.attempts <= 0 || player.getWorld() != t.at.getWorld())) {
                removeTarget(entry.getKey());
                if (player != null) plugin.messages().chat(player, "msg.treasure-gone");
                continue;
            }
            if (tick % 20 == 0) plugin.effects().treasure(t.at);
            if (s == null && tick % 20 == 0) {
                plugin.messages().bar(player, "bar.target", Map.of("attempts", t.attempts, "seconds", Math.max(0, (t.expiresAt - now) / 1000)));
            }
        }
    }

    private void removeTarget(UUID player) {
        Target target = targets.remove(player);
        if (target != null) target.mark.remove();
    }

    // Ending

    private void interrupt(Player player, String key) {
        end(player);
        plugin.messages().bar(player, key, Map.of());
        plugin.effects().sound(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
    }

    /** Removes the hook and marker. Rewards are never given here. */
    private void end(Player player) {
        Session s = sessions.remove(player.getUniqueId());
        if (s == null) return;
        nextCast.put(player.getUniqueId(), plugin.now() + RECAST_DELAY_MS);
        if (s.anchor != null) s.anchor.remove();
        s.hook.remove();
        plugin.rods().pose(player, Rods.Pose.SLACK);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        end(event.getEntity());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent event) {
        if (isFishing(event.getPlayer())) interrupt(event.getPlayer(), "bar.line-broken");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        end(event.getPlayer());
        removeTarget(id);
        nextCast.remove(id);
        forced.remove(id);
    }

    public void shutdown() {
        for (Session s : List.copyOf(sessions.values())) end(s.player);
        for (UUID id : List.copyOf(targets.keySet())) removeTarget(id);
    }
}
