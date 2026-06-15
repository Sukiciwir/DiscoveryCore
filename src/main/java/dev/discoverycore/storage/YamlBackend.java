package dev.discoverycore.storage;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * YAML storage backend.
 *
 * <p>Data file: {@code plugins/DiscoveryCore/data/discoveries.yml}
 *
 * <p>Structure:
 * <pre>
 * discoveries:
 *   FIRST_DRAGON_KILL:
 *     player-uuid: "..."
 *     player-name: "Alex"
 *     category: BOSSES
 *     type: "First Dragon Kill"
 *     object: "Ender Dragon"
 *     achievement: "slay the Ender Dragon"
 *     date: "2026-06-11"
 *     timestamp: 1234567890
 * </pre>
 */
public final class YamlBackend implements StorageBackend {

    private final File            dataFile;
    private final Logger          log;
    private FileConfiguration     yaml;

    public YamlBackend(@NotNull File dataFolder, @NotNull Logger log) {
        this.dataFile = new File(dataFolder, "discoveries.yml");
        this.log      = log;
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public void init() {
        //noinspection ResultOfMethodCallIgnored
        dataFile.getParentFile().mkdirs();
        yaml = YamlConfiguration.loadConfiguration(dataFile);
        log.info("[Storage] YAML backend initialised at " + dataFile.getPath());
    }

    @Override
    public void close() {
        save();
    }

    // ─── Operations ───────────────────────────────────────────────────────────

    @Override
    public synchronized boolean hasDiscovery(@NotNull String typeKey) {
        return yaml.contains("discoveries." + typeKey);
    }

    @Override
    public synchronized void saveDiscovery(@NotNull DiscoveryEntry entry) {
        String path = "discoveries." + entry.getTypeKey();
        yaml.set(path + ".player-uuid",  entry.getPlayerUuid().toString());
        yaml.set(path + ".player-name",  entry.getPlayerName());
        yaml.set(path + ".category",     entry.getCategory().getId());
        yaml.set(path + ".type",         entry.getDiscoveryType());
        yaml.set(path + ".object",       entry.getDiscoveryObject());
        yaml.set(path + ".achievement",  entry.getAchievementText());
        yaml.set(path + ".date",         entry.getDate().toString());
        yaml.set(path + ".timestamp",    entry.getTimestamp());
        save();
    }

    @Override
    @NotNull
    public synchronized List<DiscoveryEntry> loadAllDiscoveries() {
        List<DiscoveryEntry> list = new ArrayList<>();
        ConfigurationSection section = yaml.getConfigurationSection("discoveries");
        if (section == null) return list;

        for (String typeKey : section.getKeys(false)) {
            DiscoveryEntry entry = fromSection(typeKey, section.getConfigurationSection(typeKey));
            if (entry != null) list.add(entry);
        }

        list.sort((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));
        return list;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private DiscoveryEntry fromSection(String typeKey, ConfigurationSection s) {
        if (s == null) return null;
        try {
            UUID             uuid    = UUID.fromString(s.getString("player-uuid", ""));
            String           name    = s.getString("player-name", "Unknown");
            DiscoveryCategory cat    = DiscoveryCategory.fromString(s.getString("category", "CUSTOM"));
            String           type    = s.getString("type", typeKey);
            String           object  = s.getString("object", typeKey);
            String           ach     = s.getString("achievement", object);
            LocalDate        date    = LocalDate.parse(s.getString("date", LocalDate.now().toString()));
            long             ts      = s.getLong("timestamp", System.currentTimeMillis());
            return new DiscoveryEntry(typeKey, uuid, name, cat, dev.discoverycore.discovery.DiscoveryRarity.COMMON, 1, null, "UNKNOWN", java.util.List.of(), type, object, ach, null, date, ts, new dev.discoverycore.discovery.DiscoveryContext(-1, "UNKNOWN", "UNKNOWN", "UNKNOWN"), null, 0, 0, 0, java.util.List.of(), "{}");
        } catch (Exception e) {
            log.warning("[Storage] Skipping malformed YAML entry '" + typeKey + "': " + e.getMessage());
            return null;
        }
    }

    private void save() {
        try {
            yaml.save(dataFile);
        } catch (IOException e) {
            log.severe("[Storage] Failed to save YAML: " + e.getMessage());
        }
    }

    /** Exposed for the migration utility. */
    @NotNull
    public File getDataFile() { return dataFile; }
}
