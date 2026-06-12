package dev.discoverycore.api;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofLeaderboard;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Public API interface for the Hall of Fame system.
 *
 * <p>Obtain via {@link DiscoveryCoreAPI#getHallOfFameAPI()}.
 */
public interface HallOfFameAPI {

    /**
     * Register a data provider for a built-in {@link HofCategory}.
     *
     * <p>The provider will be called on the next scheduled refresh.
     *
     * @param category built-in category to supply data for
     * @param provider data source
     */
    void registerProvider(@NotNull HofCategory category, @NotNull HofDataProvider provider);

    /**
     * Register a fully custom leaderboard category.
     *
     * @param categoryId  unique ID (must not match any existing ID)
     * @param displayName MiniMessage display name
     * @param provider    data source
     */
    void registerCustomCategory(
            @NotNull String categoryId,
            @NotNull String displayName,
            @NotNull HofDataProvider provider);

    /**
     * Retrieve the current leaderboard for a built-in category.
     *
     * @return the leaderboard, or {@code null} if the category is disabled
     */
    @Nullable
    HofLeaderboard getLeaderboard(@NotNull HofCategory category);

    /**
     * Retrieve the current leaderboard by category ID (works for both built-in and custom).
     */
    @Nullable
    HofLeaderboard getLeaderboard(@NotNull String categoryId);

    /** All currently active leaderboards. */
    @NotNull
    Collection<HofLeaderboard> getAllLeaderboards();

    /** Force-refresh all leaderboards immediately (runs async if configured). */
    void forceRefreshAll();

    /** Force-refresh a specific built-in category. */
    void forceRefresh(@NotNull HofCategory category);
}
