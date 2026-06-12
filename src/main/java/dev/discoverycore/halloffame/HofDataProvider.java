package dev.discoverycore.halloffame;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Provides data for one Hall of Fame leaderboard category.
 *
 * <p>Implementations are registered via hooks or the public API.
 * The {@link HofManager} calls {@link #fetchTop(int)} on a schedule.
 *
 * <p>All implementations MUST be thread-safe — {@code fetchTop} may be
 * called from an async scheduler thread.
 */
public interface HofDataProvider {

    /**
     * Unique identifier matching the {@link HofCategory} name this provider serves.
     * Example: {@code "ECONOMY_BALANCE"}, {@code "PLAYTIME"}.
     */
    @NotNull
    String getCategoryId();

    /**
     * Fetch the top {@code limit} entries for this leaderboard.
     * Entries should be sorted descending by value (highest first).
     *
     * <p>Called asynchronously — do NOT touch the Bukkit main thread here.
     *
     * @param limit maximum number of entries to return
     * @return sorted list (may be shorter than {@code limit})
     */
    @NotNull
    List<HofEntry> fetchTop(int limit);
}
