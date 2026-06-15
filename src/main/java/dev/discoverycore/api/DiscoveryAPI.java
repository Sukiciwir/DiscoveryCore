package dev.discoverycore.api;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager.DiscoveryBuilder;
import dev.discoverycore.discovery.DiscoveryRarity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface DiscoveryAPI {
    
    @NotNull
    DiscoveryBuilder builder(@NotNull String typeKey);

    boolean hasDiscovery(@NotNull String typeKey);

    @Nullable
    DiscoveryEntry getDiscovery(@NotNull String typeKey);

    @NotNull
    List<DiscoveryEntry> getAllDiscoveries();

    int getTotalCount();

    void registerType(@NotNull String typeKey, @NotNull DiscoveryCategory category,
                      @NotNull String displayName, @NotNull String achievementText,
                      @NotNull String iconMaterial, @NotNull DiscoveryRarity defaultRarity,
                      int defaultImportance, @Nullable List<String> defaultTags);
}
