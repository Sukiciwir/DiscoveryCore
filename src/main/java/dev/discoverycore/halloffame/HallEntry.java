package dev.discoverycore.halloffame;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Represents a single exhibit or record in a Museum Hall.
 */
public record HallEntry(
        @NotNull UUID playerUuid,
        @NotNull String playerName,
        double value,
        @NotNull String formattedValue,
        @Nullable String description
) implements Comparable<HallEntry> {

    @Override
    public int compareTo(@NotNull HallEntry o) {
        // Sort descending by default
        return Double.compare(o.value, this.value);
    }
}
