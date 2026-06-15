package dev.discoverycore.halloffame.halls;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Museum Hall: Discovery Hall
 * Displays players weighted by Discovery importance, not sheer count.
 */
public class DiscoveryHallManager extends AbstractMuseumHall {

    public DiscoveryHallManager(DiscoveryCorePlugin plugin) {
        super(plugin, "DISCOVERY_HALL", "Hall of Discoveries");
    }

    @Override
    public void init() {
        // Here we could register a provider that polls the DiscoveryManager
        // for the sum of importance of all discoveries for each player.
        addDataProvider(() -> {
            // Placeholder: aggregate all discoveries by player and sum importance
            // For now, return empty list until the complex aggregation query is built.
            return List.of();
        });
    }
}
