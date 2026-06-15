package dev.discoverycore.discovery;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.api.events.DiscoveryUnlockedEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * The event hub of the ecosystem.
 * Forwards DiscoveryUnlockedEvent to HallOfFameCore, ChronicleCore, and DiscordBridge.
 * Also handles immediate display logic (Actionbar, sounds, fireworks).
 */
public final class DiscoveryBridge {

    private final DiscoveryCorePlugin plugin;

    public DiscoveryBridge(@NotNull DiscoveryCorePlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Announces and fires the event for a newly recorded discovery.
     * Should be called synchronously if possible.
     */
    public void announceAndFire(@NotNull DiscoveryEntry entry) {
        Runnable task = () -> {
            Player player = Bukkit.getPlayer(entry.getPlayerUuid());
            
            // 1. Fire the ecosystem event
            DiscoveryUnlockedEvent event = new DiscoveryUnlockedEvent(!Bukkit.isPrimaryThread(), player, entry);
            Bukkit.getPluginManager().callEvent(event);

            // 2. Handle immersive broadcasts via BroadcastManager
            dev.discoverycore.broadcast.BroadcastManager bm = plugin.getBroadcastManager();
            if (bm != null) {
                DiscoveryRarity rarity = entry.getRarity();

                if (rarity.hasChatBroadcast()) {
                    bm.broadcastDiscovery(entry);
                } else if (player != null) {
                    bm.sendPlayerDiscovery(player, entry);
                }
            }
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }
}
