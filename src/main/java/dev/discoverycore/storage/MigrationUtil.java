package dev.discoverycore.storage;

import dev.discoverycore.discovery.DiscoveryEntry;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.List;
import java.util.logging.Logger;

/**
 * Handles one-time migration from YAML backend → SQLite backend.
 *
 * <p>If the YAML file exists and SQLite is selected:
 * <ol>
 *   <li>Load all entries from YAML.</li>
 *   <li>Write each into SQLite (skips duplicates via INSERT OR IGNORE).</li>
 *   <li>Rename YAML file to {@code discoveries.yml.bak}.</li>
 * </ol>
 */
public final class MigrationUtil {

    private MigrationUtil() {}

    /**
     * Attempt migration from {@code yamlBackend} into {@code sqliteBackend}.
     *
     * @param yamlBackend   source (already init'd; will be closed after migration)
     * @param sqliteBackend destination (already init'd)
     * @param dataFolder    folder containing the data files (for renaming)
     * @param log           logger
     * @return number of entries migrated, or -1 if migration did not run
     */
    public static int migrate(
            @NotNull YamlBackend yamlBackend,
            @NotNull SqliteBackend sqliteBackend,
            @NotNull File dataFolder,
            @NotNull Logger log) {

        File yamlFile = new File(dataFolder, "discoveries.yml");
        if (!yamlFile.exists()) return -1;

        log.info("[Migration] YAML file found — migrating to SQLite…");

        List<DiscoveryEntry> entries = yamlBackend.loadAllDiscoveries();
        int count = 0;
        for (DiscoveryEntry entry : entries) {
            if (!sqliteBackend.hasDiscovery(entry.getTypeKey())) {
                sqliteBackend.saveDiscovery(entry);
                count++;
            }
        }

        // Rename YAML to .bak
        File bakFile = new File(dataFolder, "discoveries.yml.bak");
        if (bakFile.exists()) //noinspection ResultOfMethodCallIgnored
            bakFile.delete();

        boolean renamed = yamlFile.renameTo(bakFile);
        if (renamed) {
            log.info("[Migration] Migrated " + count + " entries. YAML renamed to discoveries.yml.bak.");
        } else {
            log.warning("[Migration] Could not rename discoveries.yml — please remove it manually.");
        }

        return count;
    }
}
