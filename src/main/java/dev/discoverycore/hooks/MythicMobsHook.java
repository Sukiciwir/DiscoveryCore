package dev.discoverycore.hooks;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Statistic;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * MythicMobs integration.
 *
 * <p>Tracks boss kills for discoveries and provides the {@code COMBAT_BOSS_KILLS} leaderboard
 * using vanilla {@link Statistic#ENTITY_KILLED} (combined) as fallback.
 */
public final class MythicMobsHook implements Listener, HofDataProvider {

    private final DiscoveryManager discoveryManager;

    public MythicMobsHook(
            @NotNull JavaPlugin plugin,
            @NotNull DiscoveryManager discoveryManager) {
        this.discoveryManager = discoveryManager;
    }

    // ─── Discovery: first MythicMob boss kill ─────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMythicDeath(MythicMobDeathEvent event) {
        if (event.getKiller() == null) return;
        if (!(event.getKiller() instanceof Player player)) return;

        String mobName = event.getMobType().getInternalName();
        String typeKey = "FIRST_MYTHIC_BOSS_KILL:" + mobName.toUpperCase();

        discoveryManager.tryRecord(
                player.getUniqueId(), player.getName(),
                DiscoveryCategory.BOSSES,
                "First Boss Kill: " + mobName,
                mobName,
                "defeat the <red>" + mobName + "</red> for the first time",
                typeKey);
    }

    // ─── HoF: COMBAT_BOSS_KILLS (vanilla PVE kill statistic) ─────────────────

    @Override
    @NotNull
    public String getCategoryId() { return HofCategory.COMBAT_BOSS_KILLS.name(); }

    @Override
    @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            try {
                int kills = op.getStatistic(Statistic.MOB_KILLS);
                if (kills <= 0) continue;
                String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                entries.add(new HofEntry(0, op.getUniqueId(), name, kills, kills + " kills", now));
            } catch (Throwable ignored) {}
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
