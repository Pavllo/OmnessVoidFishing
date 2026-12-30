package com.omnessempire.voidfishing.gui;

import com.omnessempire.voidfishing.VoidFishingPlugin;
import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import com.omnessempire.voidfishing.core.puzzle.Cell;
import com.omnessempire.voidfishing.core.puzzle.OverchargePuzzle;
import com.omnessempire.voidfishing.core.puzzle.Puzzle;
import com.omnessempire.voidfishing.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

/** Shows a puzzle, runs its clock and books its reward once, however the challenge ends. */
public final class ChallengeMenu extends Menu {
    private final Puzzle puzzle;
    private final Cell[] shown = new Cell[Puzzle.SIZE];
    private boolean settled;
    private int pulses;

    ChallengeMenu(VoidFishingPlugin plugin, Player player, PlayerData data, Puzzle puzzle) {
        super(plugin, player, data, 6);
        this.puzzle = puzzle;
    }

    /** For integration tests on a live server. */
    public Puzzle puzzle() {
        return puzzle;
    }

    @Override
    protected Component title() {
        return voice().enchant(puzzle.type);
    }

    @Override
    protected void draw() {
        java.util.Arrays.fill(shown, null);
        update();
    }

    /** Sends only changed slots, so the board does not flicker. */
    private void update() {
        Cell[] cells = puzzle.render(plugin.now());
        for (int slot = 0; slot < cells.length; slot++) {
            if (cells[slot].equals(shown[slot])) continue;
            shown[slot] = cells[slot];
            int clicked = slot;
            set(slot, slot == Puzzle.GOAL_SLOT ? goal(cells[slot]) : item(cells[slot]), c -> press(clicked, c));
        }
    }

    private void press(int slot, ClickType click) {
        puzzle.click(slot, click.isRightClick(), plugin.now());
        plugin.effects().sound(player, Sound.UI_BUTTON_CLICK, 1.4f);
        refresh();
    }

    @Override
    protected void tick(int tick) {
        // The first tick comes after the window was sent, so the time limit starts when the task is visible.
        puzzle.start(plugin.now());
        puzzle.tick(plugin.now());
        if (puzzle instanceof OverchargePuzzle cell && cell.pulses() != pulses) {
            pulses = cell.pulses();
            plugin.effects().overcharge(player, pulses / (double) cell.goal());
            plugin.effects().sound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f + pulses * 0.12f);
        }
        refresh();
    }

    private void refresh() {
        if (puzzle.isDone()) {
            settle();
            plugin.sync(() -> {
                if (plugin.menus().current(player) == this) player.closeInventory();
            });
            return;
        }
        update();
        plugin.messages().bar(player, "puzzle." + puzzle.type.id + ".bar", args(voice(), puzzle.status(plugin.now())));
    }

    /** Closing the window or losing the connection ends the challenge with whatever was already earned. */
    @Override
    protected void closed() {
        puzzle.abandon();
        settle();
    }

    private void settle() {
        if (settled) return;
        Reward reward = puzzle.takeReward();
        if (reward == null) return;
        settled = true;
        boolean success = puzzle.isSuccess();
        List<String> fresh = reward.items().keySet().stream().filter(i -> !data.discovered.contains(i)
                && !plugin.balance().items.get(i).category().matches("material|part")).toList();
        Economy.grant(data, reward);
        if (success) {
            data.addStat("challenges");
            if (puzzle.type == EnchantId.CIRCUIT_HOOK) data.addStat("motors");
        }
        plugin.players().save(data);
        Voice voice = voice();
        Map<String, Object> args = args(voice, puzzle.status(plugin.now()));
        args.put("enchant", voice.enchant(puzzle.type));
        args.put("reward", voice.rows(reward));
        if (success && puzzle.type == EnchantId.TREASURE_MAP) {
            if (player.isOnline()) plugin.fishing().placeTreasure(player, puzzle.level);
        } else if (puzzle.type == EnchantId.SAFECRACKER && !reward.isEmpty()) {
            plugin.messages().chat(player, "msg.safe-result", args);
        } else if (!reward.isEmpty()) {
            plugin.messages().chat(player, "msg.challenge-won", args);
        } else {
            plugin.messages().chat(player, puzzle.type == EnchantId.OVERCHARGE ? "msg.cell-burst" : "msg.challenge-lost", args);
        }
        for (String item : fresh) plugin.messages().chat(player, "msg.discovered", Map.of("item", voice.item(item)));
        plugin.effects().sound(player, reward.isEmpty() && !success ? Sound.BLOCK_FIRE_EXTINGUISH : Sound.ENTITY_PLAYER_LEVELUP, 1.3f);
    }

    /** The cell's value is money; puzzles themselves know no language and pass a bare number. */
    private Map<String, Object> args(Voice voice, Map<String, Object> plain) {
        Map<String, Object> args = new HashMap<>(plain);
        if (puzzle.type == EnchantId.OVERCHARGE && args.get("value") instanceof Long value) args.put("value", voice.crowns(value));
        return args;
    }

    private ItemStack goal(Cell cell) {
        ItemStack item = item(cell);
        plugin.menuIcons().enchant(player, item, puzzle.type, true);
        return item;
    }

    private ItemStack item(Cell cell) {
        if (cell.key().isEmpty()) {
            ItemStack pane = icon(material(cell.icon()), Component.empty(), List.of());
            pane.editMeta(m -> m.setHideTooltip(true));
            return pane;
        }
        Voice voice = voice();
        String key = "puzzle." + cell.key();
        Map<String, Object> args = args(voice, cell.args());
        List<Component> lore = cell.lore() ? voice.lore(key + "-lore", args) : List.of();
        ItemStack item = icon(cell.icon().equals("TILE") ? Material.BLACK_BANNER : material(cell.icon()), voice.text(key, args), lore);
        item.setAmount(Math.min(cell.amount(), item.getMaxStackSize()));
        item.editMeta(meta -> {
            if (cell.glow()) meta.setEnchantmentGlintOverride(true);
            if (meta instanceof BannerMeta banner && cell.icon().equals("TILE")) banner.setPatterns(patterns(cell.mask(), cell.lit()));
        });
        return item;
    }

    /**
     * Draws the open sides (1 up, 2 right, 4 down, 8 left) on a vanilla banner: a full stripe, then black over the
     * half that should stay closed.
     */
    static List<Pattern> patterns(int mask, boolean lit) {
        DyeColor line = lit ? DyeColor.LIME : DyeColor.WHITE;
        boolean up = (mask & 1) != 0, right = (mask & 2) != 0, down = (mask & 4) != 0, left = (mask & 8) != 0;
        List<Pattern> result = new ArrayList<>();
        if (Integer.bitCount(mask) == 1) {
            result.add(new Pattern(line, up ? PatternType.HALF_HORIZONTAL : down ? PatternType.HALF_HORIZONTAL_BOTTOM
                    : left ? PatternType.HALF_VERTICAL : PatternType.HALF_VERTICAL_RIGHT));
            return result;
        }
        Pattern across = new Pattern(line, PatternType.STRIPE_MIDDLE);
        Pattern along = new Pattern(line, PatternType.STRIPE_CENTER);
        if (up != down) {
            if (left != right) {
                result.add(across);
                result.add(new Pattern(DyeColor.BLACK, left ? PatternType.HALF_VERTICAL_RIGHT : PatternType.HALF_VERTICAL));
            }
            result.add(along);
            result.add(new Pattern(DyeColor.BLACK, up ? PatternType.HALF_HORIZONTAL_BOTTOM : PatternType.HALF_HORIZONTAL));
            if (left && right) result.add(across);
        } else {
            if (left || right) result.add(across);
            if (left != right) result.add(new Pattern(DyeColor.BLACK, left ? PatternType.HALF_VERTICAL_RIGHT : PatternType.HALF_VERTICAL));
            if (up) result.add(along);
        }
        return result;
    }
}
