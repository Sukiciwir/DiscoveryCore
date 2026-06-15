package dev.discoverycore.api;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.discovery.DiscoveryManager.DiscoveryBuilder;
import dev.discoverycore.discovery.DiscoveryRarity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Static facade providing access to DiscoveryCore's public API.
 * V2.5: Removed Hall of Fame interfaces.
 */
public final class DiscoveryCoreAPI {

    private static @Nullable DiscoveryAPI discoveryApi;

    private DiscoveryCoreAPI() {}

    public static void init(@NotNull DiscoveryCorePlugin plugin) {
        discoveryApi = new DiscoveryAPIImpl(plugin.getDiscoveryManager());
    }

    public static void shutdown() {
        discoveryApi = null;
    }

    @Nullable
    public static DiscoveryAPI getDiscoveryAPI() { return discoveryApi; }

    private record DiscoveryAPIImpl(DiscoveryManager dm) implements DiscoveryAPI {

        @Override @NotNull
        public DiscoveryBuilder builder(@NotNull String typeKey) {
            return dm.builder(typeKey);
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
                                 @NotNull String iconMaterial, @NotNull DiscoveryRarity defaultRarity,
                                 int defaultImportance, @Nullable List<String> defaultTags) {
            dm.registerTypeDefinition(new DiscoveryManager.DiscoveryTypeDefinition(
                    typeKey.toUpperCase(), category, displayName, achievementText, iconMaterial,
                    defaultRarity, defaultImportance, defaultTags));
        }
    }
}
