package com.omnessempire.voidfishing.game;

import com.omnessempire.voidfishing.core.IslandData;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;

/** Source of islands, docks and membership. A Skyblock plugin bridge would implement this instead of {@link Islands}. */
public interface IslandProvider {
    /** The island whose fishing area covers this column, or null. */
    IslandData fishingAt(Location hook);

    /** The island the player should see in the winch menu: the one they stand on, else their first. */
    IslandData ofMember(UUID player, Location at);

    List<IslandData> all();
}
