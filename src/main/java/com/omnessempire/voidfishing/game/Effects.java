package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.PlayerData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Patterns made of vanilla particles, sent per viewer with distance, density and rate limits. Never the only signal. */
public final class Effects {
    private static final Color EMERALD = Color.fromRGB(0x1FD67A);
    private static final Color GOLD = Color.fromRGB(0xFFC62B);
    private static final Color BLUE = Color.fromRGB(0x36A3FF);
    private static final Color PURPLE = Color.fromRGB(0xB04DFF);

    private final VoidFishingPlugin plugin;
    /** Steps that return true once they are finished. */
    private final List<IntPredicate> running = new ArrayList<>();
    private final List<int[]> ages = new ArrayList<>();
    private final Map<UUID, Integer> sent = new HashMap<>();
    private int tick;

    public Effects(VoidFishingPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        if (++tick % 20 == 0) sent.clear();
        for (int i = running.size() - 1; i >= 0; i--) {
            if (running.get(i).test(ages.get(i)[0]++)) {
                running.remove(i);
                ages.remove(i);
            }
        }
    }

    private void run(IntPredicate step) {
        if (!plugin.settings().particles() || running.size() > 200) return;
        running.add(step);
        ages.add(new int[1]);
    }

    /** @param index position in the pattern; reduced density leaves out every second point */
    private void point(Location at, Color color, float size, int index) {
        if (!plugin.settings().particles()) return;
        double reach = plugin.settings().particleDistance();
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        for (Player viewer : at.getWorld().getPlayers()) {
            if (viewer.getLocation().distanceSquared(at) > reach * reach) continue;
            PlayerData data = plugin.players().get(viewer);
            String choice = data == null ? "normal" : data.particles;
            if (choice.equals("off")) continue;
            if ((choice.equals("reduced") || plugin.settings().reducedDensity()) && index % 2 == 1) continue;
            if (sent.merge(viewer.getUniqueId(), 1, Integer::sum) > plugin.settings().particleLimit()) continue;
            viewer.spawnParticle(Particle.DUST, at.getX(), at.getY(), at.getZ(), 1, 0, 0, 0, 0, dust);
        }
    }

    private static Location between(Location a, Location b, double share) {
        return a.clone().add(b.toVector().subtract(a.toVector()).multiply(share));
    }

    /** Emerald trail that runs to where the hook stopped. */
    public void cast(Location rod, Location hook) {
        run(age -> {
            for (int i = 0; i < 4; i++) point(between(rod, hook, (age * 4 + i + 1) / 16.0), EMERALD, 0.9f, i);
            return age >= 3;
        });
    }

    /** Two golden arcs from below and both sides, meeting at the hook. */
    public void magnet(Location hook) {
        run(age -> {
            double t = (age + 1) / 10.0;
            for (int side = -1; side <= 1; side += 2) {
                double angle = Math.PI * t;
                point(hook.clone().add(side * 1.6 * (1 - t), Math.sin(angle) * 0.9 - 0.8 * (1 - t), side * 0.5 * (1 - t)), GOLD, 1.0f, side == 1 ? 1 : 0);
            }
            return age >= 9;
        });
    }

    /** Blue pulse up the line. */
    public void circuit(Location hook, Location rod) {
        run(age -> {
            for (int i = 0; i < 3; i++) point(between(hook, rod, Math.min(1, (age * 3 + i) / 24.0)), BLUE, 1.1f, i);
            return age >= 7;
        });
    }

    /** One wide purple ring around the hook. */
    public void rare(Location hook) {
        run(age -> {
            double radius = 0.5 + age * 0.3;
            for (int i = 0; i < 16; i++) {
                double angle = Math.PI * 2 * i / 16;
                point(hook.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius), PURPLE, 1.2f, i);
            }
            return age >= 4;
        });
    }

    /** One charge pulse; the caller fires it on every pulse, so they come closer together as the cell fills. */
    public void overcharge(Player player, double fill) {
        Vector ahead = player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() < 0.01) ahead = new Vector(1, 0, 0);
        Location center = player.getLocation().add(0, 1, 0).add(ahead.normalize().multiply(1.8));
        Color color = Color.fromRGB(255, (int) (220 * (1 - Math.clamp(fill, 0, 1))), 40);
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI * 2 * i / 10;
            point(center.clone().add(Math.cos(angle) * 0.6, Math.sin(angle) * 0.6, 0), color, 1.0f, i);
        }
    }

    public void treasure(Location target) {
        for (int i = 0; i < 6; i++) point(target.clone().add(0, i * 0.3, 0), GOLD, 1.0f, i);
    }

    public void sound(Player player, Sound sound, float pitch) {
        PlayerData data = plugin.players().get(player);
        if (data == null || data.sounds) player.playSound(player, sound, SoundCategory.PLAYERS, 0.7f, pitch);
    }
}
