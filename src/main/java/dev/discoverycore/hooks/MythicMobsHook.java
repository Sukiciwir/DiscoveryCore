package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

public final class MythicMobsHook implements Listener {

    private final DiscoveryManager discoveryManager;

    public MythicMobsHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager) {
        this.discoveryManager = discoveryManager;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getLogger().info("[Hook] MythicMobs: connected.");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMythicMobDeath(MythicMobDeathEvent event) {
        if (!(event.getKiller() instanceof Player killer)) return;

        String bossName = event.getMobType().getInternalName();
        String safeKey = "FIRST_MYTHIC_KILL:" + bossName.toUpperCase().replaceAll("[^A-Z0-9_]", "_");

        discoveryManager.builder(safeKey)
                .player(killer.getUniqueId(), killer.getName())
                .category(DiscoveryCategory.EVENT) // Or a specific BOSS category
                .object(bossName)
                .achievement("defeat <red>" + bossName + "</red>")
                .record();
    }
}
