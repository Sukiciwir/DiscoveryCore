package dev.discoverycore.halloffame;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Represents one entry in a Hall of Fame leaderboard.
 * Rank is assigned after sorting; it is mutable.
 */
public final class HofEntry {

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")
                             .withZone(ZoneId.systemDefault());

    private int    rank;
    private final UUID   playerUuid;
    private final String playerName;
    private final double value;
    private final String formattedValue; // pre-formatted for display
    private final long   lastUpdated;    // epoch millis

    public HofEntry(int rank,
                    @NotNull UUID playerUuid,
                    @NotNull String playerName,
                    double value,
                    @NotNull String formattedValue,
                    long lastUpdated) {
        this.rank           = rank;
        this.playerUuid     = playerUuid;
        this.playerName     = playerName;
        this.value          = value;
        this.formattedValue = formattedValue;
        this.lastUpdated    = lastUpdated;
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    public int    getRank()           { return rank; }
    public void   setRank(int rank)   { this.rank = rank; }

    @NotNull public UUID   getPlayerUuid()     { return playerUuid; }
    @NotNull public String getPlayerName()     { return playerName; }
    public double          getValue()          { return value; }
    @NotNull public String getFormattedValue() { return formattedValue; }
    public long            getLastUpdated()    { return lastUpdated; }

    @NotNull
    public String getFormattedLastUpdated() {
        return TS_FMT.format(Instant.ofEpochMilli(lastUpdated));
    }

    @Override
    public String toString() {
        return "HofEntry{rank=" + rank + ", player='" + playerName + "', value=" + value + '}';
    }
}
