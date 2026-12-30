package com.omnessempire.voidfishing.core;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The twelve enchants. IDs are persisted and also name the icon files, so never change them. */
public enum EnchantId {
    COIN_MAGNET("coin_magnet", "GOLD_NUGGET", false),
    DOUBLE_HOOK("double_hook", "TRIPWIRE_HOOK", false),
    APPRAISER("appraiser", "SPYGLASS", false),
    COMBO_REEL("combo_reel", "BLAZE_POWDER", false),
    SAFECRACKER("safecracker", "IRON_DOOR", true),
    CIRCUIT_HOOK("circuit_hook", "REDSTONE", true),
    KEYSMITH("keysmith", "TRIAL_KEY", true),
    RELIC_FORGE("relic_forge", "ANVIL", true),
    OVERCHARGE("overcharge", "LIGHTNING_ROD", true),
    TREASURE_MAP("treasure_map", "FILLED_MAP", true),
    TIME_CAPSULE("time_capsule", "CLOCK", true),
    CARGO_WINCH("cargo_winch", "CHEST_MINECART", true);

    public final String id;
    /** Vanilla icon material name. */
    public final String icon;
    /** Whether this enchant unlocks a special catch with a challenge. */
    public final boolean special;

    EnchantId(String id, String icon, boolean special) {
        this.id = id;
        this.icon = icon;
        this.special = special;
    }

    public static Optional<EnchantId> byId(String id) {
        return Arrays.stream(values()).filter(e -> e.id.equals(id)).findFirst();
    }

    public static List<EnchantId> specials() {
        return Arrays.stream(values()).filter(e -> e.special).toList();
    }
}
