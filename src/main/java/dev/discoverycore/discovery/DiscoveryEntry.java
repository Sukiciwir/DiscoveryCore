package dev.discoverycore.discovery;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Immutable record representing a single "first-ever" discovery on the server.
 *
 * <p>Stored permanently — once recorded, never changes.
 */
public final class DiscoveryEntry {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    /** Unique key identifying this discovery type (e.g. "FIRST_DRAGON_KILL"). */
    private final String typeKey;

    private final UUID              playerUuid;
    private final String            playerName;
    private final DiscoveryCategory category;

    /** Human-readable type label (e.g. "First Dragon Kill"). */
    private final String discoveryType;

    /** The specific object discovered (e.g. "Mythic Trident", "Ender Dragon"). */
    private final String discoveryObject;

    /** Achievement broadcast verb phrase (e.g. "slay the Ender Dragon"). */
    private final String achievementText;

    private final LocalDate date;
    private final long      timestamp; // epoch millis

    public DiscoveryEntry(
            @NotNull String typeKey,
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull DiscoveryCategory category,
            @NotNull String discoveryType,
            @NotNull String discoveryObject,
            @NotNull String achievementText,
            @NotNull LocalDate date,
            long timestamp) {
        this.typeKey         = typeKey;
        this.playerUuid      = playerUuid;
        this.playerName      = playerName;
        this.category        = category;
        this.discoveryType   = discoveryType;
        this.discoveryObject = discoveryObject;
        this.achievementText = achievementText;
        this.date            = date;
        this.timestamp       = timestamp;
    }

    // ─── Convenience constructor (uses current time) ───────────────────────────

    public DiscoveryEntry(
            @NotNull String typeKey,
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull DiscoveryCategory category,
            @NotNull String discoveryType,
            @NotNull String discoveryObject,
            @NotNull String achievementText) {
        this(typeKey, playerUuid, playerName, category, discoveryType, discoveryObject,
                achievementText, LocalDate.now(), System.currentTimeMillis());
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    @NotNull public String            getTypeKey()         { return typeKey; }
    @NotNull public UUID              getPlayerUuid()      { return playerUuid; }
    @NotNull public String            getPlayerName()      { return playerName; }
    @NotNull public DiscoveryCategory getCategory()        { return category; }
    @NotNull public String            getDiscoveryType()   { return discoveryType; }
    @NotNull public String            getDiscoveryObject() { return discoveryObject; }
    @NotNull public String            getAchievementText() { return achievementText; }
    @NotNull public LocalDate         getDate()            { return date; }
    public long                       getTimestamp()       { return timestamp; }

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
