package dev.discoverycore.halloffame;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.broadcast.BroadcastManager;
import dev.discoverycore.config.MainConfig;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.logging.Logger;

/**
 * Manages all Hall of Fame leaderboards.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Maintain a registry of {@link HofLeaderboard} per {@link HofCategory}.</li>
 *   <li>Schedule async periodic refresh of all boards.</li>
 *   <li>Detect #1-change events and trigger broadcasts.</li>
 *   <li>Support custom categories registered via the public API.</li>
 * </ul>
 */
public class HofManager {

    private final DiscoveryCorePlugin                    plugin;
    private final MainConfig                             config;
    private final Logger                                 log;
    private final Map<String, HofLeaderboard>            leaderboards = new LinkedHashMap<>();
    private final Map<String, HofDataProvider>           customProviders = new LinkedHashMap<>();

    private @Nullable BroadcastManager broadcastManager;
    private @Nullable BukkitTask        refreshTask;

    public HofManager(@NotNull DiscoveryCorePlugin plugin, @NotNull MainConfig config) {
        this.plugin  = plugin;
        this.config  = config;
        this.log     = plugin.getLogger();
    }

    public void setBroadcastManager(@NotNull BroadcastManager broadcastManager) {
        this.broadcastManager = broadcastManager;
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    public void load() {
        for (HofCategory cat : HofCategory.values()) {
            MainConfig.HofCategoryConfig catCfg = config.getHofCategoryConfig(cat);
            if (!catCfg.enabled()) continue;

            HofLeaderboard board = new HofLeaderboard(cat, config.getHofEntriesPerLeaderboard());
            leaderboards.put(cat.name(), board);
        }

        log.info("[HoF] " + leaderboards.size() + " leaderboard slots initialised.");
    }

    /** Schedule the async refresh task. Call after all hooks are registered. */
    public void startRefreshTask() {
        long intervalTicks = (long) config.getHofRefreshIntervalMinutes() * 60L * 20L;

        Runnable refreshJob = () -> {
            long before = System.currentTimeMillis();
            List<String> changed = new ArrayList<>();

            for (HofLeaderboard board : leaderboards.values()) {
                if (!board.hasProvider()) continue;
                try {
                    boolean topChanged = board.refresh();
                    if (topChanged) changed.add(board.getCategory().name());
                } catch (Exception e) {
                    log.warning("[HoF] Refresh error for " + board.getCategory().name() + ": " + e.getMessage());
                }
            }

            long elapsed = System.currentTimeMillis() - before;
            if (elapsed > config.getRefreshWarnMs()) {
                log.warning("[HoF] Refresh took " + elapsed + "ms (threshold: " + config.getRefreshWarnMs() + "ms).");
            }

            // Broadcast changes on main thread
            if (!changed.isEmpty() && broadcastManager != null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    for (String catName : changed) {
                        HofLeaderboard board = leaderboards.get(catName);
                        if (board == null) continue;
                        HofEntry top = board.getTop();
                        String prev = board.getPreviousTop();
                        if (top != null && config.isHofRecordChangeBroadcast()) {
                            broadcastManager.broadcastHofChange(top, board.getCategory(), prev != null ? prev : "");
                        }
                    }
                });
            }
        };

        if (config.isAsyncRefresh()) {
            refreshTask = plugin.getServer().getScheduler()
                    .runTaskTimerAsynchronously(plugin, refreshJob, intervalTicks, intervalTicks);
        } else {
            refreshTask = plugin.getServer().getScheduler()
                    .runTaskTimer(plugin, refreshJob, intervalTicks, intervalTicks);
        }

        log.info("[HoF] Refresh task started (interval: " + config.getHofRefreshIntervalMinutes() + " min).");
    }

    public void stopRefreshTask() {
        if (refreshTask != null && !refreshTask.isCancelled()) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    // ─── Provider Registration ────────────────────────────────────────────────

    /** Register a data provider for a built-in HoF category. */
    public void registerProvider(@NotNull HofCategory category, @NotNull HofDataProvider provider) {
        HofLeaderboard board = leaderboards.get(category.name());
        if (board != null) {
            board.setProvider(provider);
            log.info("[HoF] Provider registered for " + category.name() + " ← " + provider.getCategoryId());
        }
    }

    /**
     * Register a fully custom leaderboard category with its provider.
     * The category ID must be unique.
     */
    public void registerCustomCategory(@NotNull String categoryId,
                                       @NotNull String displayName,
                                       @NotNull HofDataProvider provider) {
        if (leaderboards.containsKey(categoryId)) {
            log.warning("[HoF] Custom category '" + categoryId + "' already registered — skipping.");
            return;
        }
        customProviders.put(categoryId, provider);
        // Create a leaderboard backed by the custom provider
        HofCustomLeaderboard board = new HofCustomLeaderboard(categoryId, displayName, config.getHofEntriesPerLeaderboard());
        board.setProvider(provider);
        leaderboards.put(categoryId, board);
        log.info("[HoF] Custom leaderboard registered: " + categoryId);
    }

    // ─── Queries ──────────────────────────────────────────────────────────────

    @Nullable
    public HofLeaderboard getLeaderboard(@NotNull HofCategory category) {
        return leaderboards.get(category.name());
    }

    @Nullable
    public HofLeaderboard getLeaderboard(@NotNull String categoryId) {
        return leaderboards.get(categoryId.toUpperCase());
    }

    @NotNull
    public Collection<HofLeaderboard> getAllLeaderboards() {
        return Collections.unmodifiableCollection(leaderboards.values());
    }

    /** Force-refresh a specific category immediately (runs on caller's thread). */
    public void forceRefresh(@NotNull HofCategory category) {
        HofLeaderboard board = leaderboards.get(category.name());
        if (board != null) board.refresh();
    }

    /** Force-refresh all categories immediately (runs on caller's thread). */
    public void forceRefreshAll() {
        for (HofLeaderboard board : leaderboards.values()) {
            if (board.hasProvider()) board.refresh();
        }
    }

    /** Clear all entries from a specific leaderboard. */
    public void reset(@NotNull HofCategory category) {
        HofLeaderboard board = leaderboards.get(category.name());
        if (board == null) return;
        // Create a fresh leaderboard with the same provider
        HofDataProvider provider = board.hasProvider() ? getProviderOf(board) : null;
        HofLeaderboard fresh = new HofLeaderboard(category, config.getHofEntriesPerLeaderboard());
        if (provider != null) fresh.setProvider(provider);
        leaderboards.put(category.name(), fresh);
        log.info("[HoF] Leaderboard reset: " + category.name());
    }

    private @Nullable HofDataProvider getProviderOf(HofLeaderboard board) {
        if (board instanceof HofCustomLeaderboard custom) {
            return customProviders.get(custom.getCategoryId());
        }
        return null;
    }

    public int getActiveLeaderboardCount() {
        return (int) leaderboards.values().stream().filter(HofLeaderboard::hasProvider).count();
    }

    // ─── Inner: custom leaderboard wrapper ────────────────────────────────────

    public class  HofCustomLeaderboard extends HofLeaderboard {
        private final String categoryId;
        private final String displayName;

        public HofCustomLeaderboard(String categoryId, String displayName, int maxEntries) {
            super(null, maxEntries); // category = null for custom
            this.categoryId  = categoryId;
            this.displayName = displayName;
        }

        public String getCategoryId()  { return categoryId; }
        public String getDisplayName() { return displayName; }
    }
}
