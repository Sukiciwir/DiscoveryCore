package dev.discoverycore.api;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofLeaderboard;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Static facade providing access to DiscoveryCore's public API.
 *
 * <p>Usage from another plugin:
 * <pre>
 * if (Bukkit.getPluginManager().isPluginEnabled("DiscoveryCore")) {
 *     DiscoveryCoreAPI.getDiscoveryAPI().tryRecord(uuid, name,
 *         DiscoveryCategory.CUSTOM, "My Type", "My Object", "do something cool", "MY_DISCOVERY");
 * }
 * </pre>
 *
 * <p>Both APIs are available as soon as DiscoveryCore's {@code onEnable} completes.
 */
public final class DiscoveryCoreAPI {

    private static @Nullable DiscoveryAPI    discoveryApi;
    private static @Nullable HallOfFameAPI   hofApi;

    private DiscoveryCoreAPI() {}

    /** Called internally by {@link DiscoveryCorePlugin#onEnable()}. */
    public static void init(@NotNull DiscoveryCorePlugin plugin) {
        DiscoveryManager  dm  = plugin.getDiscoveryManager();
        HofManager        hm  = plugin.getHofManager();

        discoveryApi = new DiscoveryAPIImpl(dm);
        hofApi       = new HallOfFameAPIImpl(hm);
    }

    /** Called internally by {@link DiscoveryCorePlugin#onDisable()}. */
    public static void shutdown() {
        discoveryApi = null;
        hofApi       = null;
    }

    /**
     * @return the Discovery API, or {@code null} if DiscoveryCore is not loaded.
     */
    @Nullable
    public static DiscoveryAPI getDiscoveryAPI() { return discoveryApi; }

    /**
     * @return the Hall of Fame API, or {@code null} if DiscoveryCore is not loaded.
     */
    @Nullable
    public static HallOfFameAPI getHallOfFameAPI() { return hofApi; }

    // ─── Implementation: DiscoveryAPI ─────────────────────────────────────────

    private record DiscoveryAPIImpl(DiscoveryManager dm) implements DiscoveryAPI {

        @Override @NotNull
        public Optional<DiscoveryEntry> tryRecord(
                @NotNull UUID playerUuid, @NotNull String playerName,
                @NotNull DiscoveryCategory category, @NotNull String discoveryType,
                @NotNull String discoveryObject, @NotNull String achievementText,
                @NotNull String typeKey) {
            return dm.tryRecord(playerUuid, playerName, category,
                    discoveryType, discoveryObject, achievementText, typeKey);
        }

        @Override public boolean hasDiscovery(@NotNull String typeKey) {
            return dm.hasDiscovery(typeKey);
        }

        @Override @Nullable
        public DiscoveryEntry getDiscovery(@NotNull String typeKey) {
            return dm.getDiscovery(typeKey);
        }

        @Override @NotNull
        public List<DiscoveryEntry> getAllDiscoveries() { return dm.getAllDiscoveries(); }

        @Override public int getTotalCount() { return dm.getTotalCount(); }

        @Override
        public void registerType(@NotNull String typeKey, @NotNull DiscoveryCategory category,
                                 @NotNull String displayName, @NotNull String achievementText,
                                 @NotNull String iconMaterial) {
            dm.registerTypeDefinition(new DiscoveryManager.DiscoveryTypeDefinition(
                    typeKey.toUpperCase(), category, displayName, achievementText, iconMaterial));
        }
    }

    // ─── Implementation: HallOfFameAPI ────────────────────────────────────────

    private record HallOfFameAPIImpl(HofManager hm) implements HallOfFameAPI {

        @Override
        public void registerProvider(@NotNull HofCategory category, @NotNull HofDataProvider provider) {
            hm.registerProvider(category, provider);
        }

        @Override
        public void registerCustomCategory(@NotNull String categoryId, @NotNull String displayName,
                                           @NotNull HofDataProvider provider) {
            hm.registerCustomCategory(categoryId, displayName, provider);
        }

        @Override @Nullable
        public HofLeaderboard getLeaderboard(@NotNull HofCategory category) {
            return hm.getLeaderboard(category);
        }

        @Override @Nullable
        public HofLeaderboard getLeaderboard(@NotNull String categoryId) {
            return hm.getLeaderboard(categoryId);
        }

        @Override @NotNull
        public Collection<HofLeaderboard> getAllLeaderboards() { return hm.getAllLeaderboards(); }

        @Override public void forceRefreshAll() { hm.forceRefreshAll(); }

        @Override public void forceRefresh(@NotNull HofCategory category) { hm.forceRefresh(category); }
    }
}
