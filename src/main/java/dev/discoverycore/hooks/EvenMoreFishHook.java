package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.halls.FishingHallManager;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

public final class EvenMoreFishHook implements Listener {

    public EvenMoreFishHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull FishingHallManager fishingHall) {
        plugin.getLogger().info("[Hook] EvenMoreFish: stub loaded.");
        // Implementation disabled due to missing API dependency.
    }
}
