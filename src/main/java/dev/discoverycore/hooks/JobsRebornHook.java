package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * JobsReborn integration (reflection-based — no compile-time dependency).
 *
 * <p>Provides the {@code SKILLS_JOBS} leaderboard via JobsReborn's API.
 */
public final class JobsRebornHook implements HofDataProvider {

    private final Object jobsPlugin;

    public JobsRebornHook(@NotNull JavaPlugin plugin, @NotNull HofManager hofManager) {
        jobsPlugin = Bukkit.getPluginManager().getPlugin("JobsReborn");
        hofManager.registerProvider(HofCategory.SKILLS_JOBS, this);
    }

    @Override @NotNull public String getCategoryId() { return HofCategory.SKILLS_JOBS.name(); }

    @Override @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        try {
            // com.gamingmesh.jobs.Jobs → getPlayerManager() → getJobsPlayer(OfflinePlayer) → getTotalLevels()
            Class<?>  jobsClass  = Class.forName("com.gamingmesh.jobs.Jobs");
            Method    getPM      = jobsClass.getMethod("getPlayerManager");
            Object    pm         = getPM.invoke(null);
            Method    getPlayer  = pm.getClass().getMethod("getJobsPlayer", OfflinePlayer.class);
            Method    getTotalLv = null;

            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                try {
                    Object jp = getPlayer.invoke(pm, op);
                    if (jp == null) continue;
                    if (getTotalLv == null) getTotalLv = jp.getClass().getMethod("getTotalLevels");
                    int level = (int) getTotalLv.invoke(jp);
                    if (level <= 0) continue;
                    String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                    entries.add(new HofEntry(0, op.getUniqueId(), name, level, "Lv " + level, now));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
