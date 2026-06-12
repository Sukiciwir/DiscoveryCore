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
 * Playtime leaderboard provider using {@link Statistic#PLAY_ONE_MINUTE}.
 *
 * <p>Converts ticks → hours for display.
 * 1 hour = 20 ticks/sec × 60 sec × 60 min = 72,000 ticks.
 */
public final class PlaytimeProvider implements HofDataProvider {

    private static final long TICKS_PER_HOUR = 72_000L;

    @Override @NotNull public String getCategoryId() { return HofCategory.PLAYTIME.name(); }

    @Override @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            try {
                int ticks = op.getStatistic(Statistic.PLAY_ONE_MINUTE);
                if (ticks <= 0) continue;
                double hours = (double) ticks / TICKS_PER_HOUR;
                String name  = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                String formatted = String.format("%.1fh", hours);
                entries.add(new HofEntry(0, op.getUniqueId(), name, hours, formatted, now));
            } catch (Throwable ignored) {}
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
