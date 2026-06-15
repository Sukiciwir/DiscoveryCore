package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryManager;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

public final class TheosisHook implements Listener {

    public TheosisHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager) {
        plugin.getLogger().info("[Hook] Theosis: stub loaded.");
        // Implementation disabled due to missing API dependency.
    }
}
