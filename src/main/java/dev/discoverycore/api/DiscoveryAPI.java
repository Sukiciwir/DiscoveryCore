package dev.discoverycore.api;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Public API interface for the Discovery system.
 *
 * <p>Obtain via {@link DiscoveryCoreAPI#getDiscoveryAPI()}.
 */
public interface DiscoveryAPI {

    /**
     * Attempt to record a "first ever" discovery.
     *
     * @param playerUuid     the player who made the discovery
     * @param playerName     display name of the player
     * @param category       broad category
     * @param discoveryType  human-readable type label
     * @param discoveryObject the specific object/boss/item discovered
     * @param achievementText verb phrase for the broadcast ("obtain a Mythic Trident")
     * @param typeKey        unique identifier for this discovery type
     * @return the new {@link DiscoveryEntry} if this is the first time, or empty if already recorded
     */
    @NotNull
    Optional<DiscoveryEntry> tryRecord(
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull DiscoveryCategory category,
            @NotNull String discoveryType,
            @NotNull String discoveryObject,
            @NotNull String achievementText,
            @NotNull String typeKey);

    /** Returns {@code true} if the discovery with the given type-key has been recorded. */
    boolean hasDiscovery(@NotNull String typeKey);

    /** Returns the discovery entry for the given type-key, or {@code null} if not recorded. */
    @Nullable
    DiscoveryEntry getDiscovery(@NotNull String typeKey);

    /** All discoveries, sorted newest first. */
    @NotNull
    List<DiscoveryEntry> getAllDiscoveries();

    /** Total number of recorded discoveries. */
    int getTotalCount();

    /**
     * Register a custom discovery type definition.
     * This allows the discovery to appear in the GUI with the correct name and icon.
     */
    void registerType(
            @NotNull String typeKey,
            @NotNull DiscoveryCategory category,
            @NotNull String displayName,
            @NotNull String achievementText,
            @NotNull String iconMaterial);
}
