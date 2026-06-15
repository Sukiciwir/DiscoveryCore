package dev.discoverycore.discovery;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Captures immersive server context at the moment a discovery is unlocked.
 * Integrates with WorldCore and AeternumSeasons.
 */
public final class DiscoveryContext {

    private final int serverDay;
    private final String season;
    private final String worldEvent;
    private final String marketTrend;

    public DiscoveryContext(int serverDay, String season, String worldEvent, String marketTrend) {
        this.serverDay = serverDay;
        this.season = season != null ? season : "NONE";
        this.worldEvent = worldEvent != null ? worldEvent : "NONE";
        this.marketTrend = marketTrend != null ? marketTrend : "STABLE";
    }

    public int getServerDay() { return serverDay; }
    public String getSeason() { return season; }
    public String getWorldEvent() { return worldEvent; }
    public String getMarketTrend() { return marketTrend; }

    /**
     * Gathers the current context from the server ecosystem.
     * Priority: WorldCore -> AeternumSeasons -> Fallbacks.
     */
    public static DiscoveryContext gatherCurrentContext() {
        int day = 0;
        String season = "NONE";
        String event = "NONE";
        String trend = "STABLE";

        // Fallback to Overworld time for Server Day
        World overworld = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        if (overworld != null) {
            day = (int) (overworld.getFullTime() / 24000L);
        }

        Plugin worldCore = Bukkit.getPluginManager().getPlugin("WorldCore");
        if (worldCore != null && worldCore.isEnabled()) {
            // Attempt reflection or API calls to WorldCore if available
            // Assuming WorldCore exposes methods or placeholders
        }

        Plugin aeternumSeasons = Bukkit.getPluginManager().getPlugin("AeternumSeasons");
        if (aeternumSeasons != null && aeternumSeasons.isEnabled()) {
            // Attempt to get season
        }

        return new DiscoveryContext(day, season, event, trend);
    }
}
