package dev.discoverycore.discovery;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable record representing a single "first-ever" discovery on the server.
 * V2.5: Extensively expanded to support immersive history recording.
 */
public final class DiscoveryEntry {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    // Core Identity
    private final String typeKey;
    private final UUID playerUuid;
    private final String playerName;
    
    // Categorization
    private final DiscoveryCategory category;
    private final DiscoveryRarity rarity;
    private final int importance;
    private final String series;
    private final String sourcePlugin;
    private final List<String> tags;

    // Display
    private final String discoveryType;
    private final String discoveryObject;
    private final String achievementText;
    private final String quote;

    // Context & Immersive Timestamp
    private final LocalDate date;
    private final long timestamp; // epoch millis
    private final DiscoveryContext context;

    // Location & Witnesses
    private final String world;
    private final int x;
    private final int y;
    private final int z;
    private final List<UUID> witnesses;

    // Arbitrary Data
    private final String metadata; // JSON string

    public DiscoveryEntry(
            @NotNull String typeKey,
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull DiscoveryCategory category,
            @NotNull DiscoveryRarity rarity,
            int importance,
            @Nullable String series,
            @NotNull String sourcePlugin,
            @NotNull List<String> tags,
            @NotNull String discoveryType,
            @NotNull String discoveryObject,
            @NotNull String achievementText,
            @Nullable String quote,
            @NotNull LocalDate date,
            long timestamp,
            @NotNull DiscoveryContext context,
            @Nullable String world,
            int x, int y, int z,
            @NotNull List<UUID> witnesses,
            @NotNull String metadata) {
        
        this.typeKey = typeKey;
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.category = category;
        this.rarity = rarity;
        this.importance = importance;
        this.series = series;
        this.sourcePlugin = sourcePlugin;
        this.tags = new ArrayList<>(tags);
        this.discoveryType = discoveryType;
        this.discoveryObject = discoveryObject;
        this.achievementText = achievementText;
        this.quote = quote;
        this.date = date;
        this.timestamp = timestamp;
        this.context = context;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.witnesses = new ArrayList<>(witnesses);
        this.metadata = metadata;
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    @NotNull public String getTypeKey() { return typeKey; }
    @NotNull public UUID getPlayerUuid() { return playerUuid; }
    @NotNull public String getPlayerName() { return playerName; }
    
    @NotNull public DiscoveryCategory getCategory() { return category; }
    @NotNull public DiscoveryRarity getRarity() { return rarity; }
    public int getImportance() { return importance; }
    @Nullable public String getSeries() { return series; }
    @NotNull public String getSourcePlugin() { return sourcePlugin; }
    @NotNull public List<String> getTags() { return Collections.unmodifiableList(tags); }

    @NotNull public String getDiscoveryType() { return discoveryType; }
    @NotNull public String getDiscoveryObject() { return discoveryObject; }
    @NotNull public String getAchievementText() { return achievementText; }
    @Nullable public String getQuote() { return quote; }

    @NotNull public LocalDate getDate() { return date; }
    public long getTimestamp() { return timestamp; }
    @NotNull public DiscoveryContext getContext() { return context; }

    @Nullable public String getWorld() { return world; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    @NotNull public List<UUID> getWitnesses() { return Collections.unmodifiableList(witnesses); }

    @NotNull public String getMetadata() { return metadata; }

    /** Formatted date string: "11 Jun 2026". */
    @NotNull
    public String getFormattedDate() {
        return date.format(DATE_FMT);
    }

    /** Instant derived from stored epoch millis. */
    @NotNull
    public Instant getInstant() {
        return Instant.ofEpochMilli(timestamp);
    }
}
