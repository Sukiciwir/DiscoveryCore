package dev.discoverycore.halloffame.providers;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Generic leaderboard provider backed by a vanilla Bukkit {@link Statistic}.
 *
 * <p>Used for COMBAT_KILLS, COMBAT_DEATHS, etc.
 */
public final class VanillaStatProvider implements HofDataProvider {

    private final HofCategory category;
    private final Statistic   statistic;
    private final String      formatString; // printf format, e.g. "%d kills"

    public VanillaStatProvider(
            @NotNull HofCategory category,
            @NotNull Statistic statistic,
            @NotNull String formatString) {
        this.category     = category;
        this.statistic    = statistic;
        this.formatString = formatString;
    }

    @Override @NotNull public String getCategoryId() { return category.name(); }

    @Override @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            try {
                int value = op.getStatistic(statistic);
                if (value <= 0) continue;
                String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                entries.add(new HofEntry(0, op.getUniqueId(), name, value,
                        String.format(formatString, value), now));
            } catch (Throwable ignored) {}
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
