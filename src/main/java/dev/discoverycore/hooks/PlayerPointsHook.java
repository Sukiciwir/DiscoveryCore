package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.halls.WealthHallManager;
import org.jetbrains.annotations.NotNull;

public final class PlayerPointsHook {

    public PlayerPointsHook(@NotNull DiscoveryCorePlugin plugin, @NotNull WealthHallManager wealthHall) {
        plugin.getLogger().info("[Hook] PlayerPoints: stub loaded.");
        // Implementation disabled due to missing API dependency. Use reflection in future.
    }
}
