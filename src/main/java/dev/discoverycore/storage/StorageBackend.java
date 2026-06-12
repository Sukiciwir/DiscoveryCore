package dev.discoverycore.storage;

import dev.discoverycore.discovery.DiscoveryEntry;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Abstraction over the persistence backend (SQLite or YAML).
 *
 * <p>Implementations must be thread-safe — some calls happen from async tasks.
 */
public interface StorageBackend {

    /** Initialise the backend (create tables, load files, etc.). */
    void init() throws Exception;

    /** Cleanly close any open connections or file handles. */
    void close();

    /** Returns {@code true} if a discovery with the given type-key already exists. */
    boolean hasDiscovery(@NotNull String typeKey);

    /** Persist a new discovery entry. Called only once per typeKey. */
    void saveDiscovery(@NotNull DiscoveryEntry entry);

    /** Load all stored discovery entries (used on plugin startup). */
    @NotNull
    List<DiscoveryEntry> loadAllDiscoveries();
}
