package dev.discoverycore.storage;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * SQLite storage backend.
 *
 * <p>Data file: {@code plugins/DiscoveryCore/data/discoveries.db}
 *
 * <p>Schema:
 * <pre>
 * CREATE TABLE discoveries (
 *   type_key         TEXT PRIMARY KEY,
 *   player_uuid      TEXT NOT NULL,
 *   player_name      TEXT NOT NULL,
 *   category         TEXT NOT NULL,
 *   discovery_type   TEXT NOT NULL,
 *   discovery_object TEXT NOT NULL,
 *   achievement_text TEXT NOT NULL,
 *   discovery_date   TEXT NOT NULL,
 *   timestamp        INTEGER NOT NULL
 * );
 * </pre>
 */
public final class SqliteBackend implements StorageBackend {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS discoveries (
              type_key         TEXT PRIMARY KEY,
              player_uuid      TEXT NOT NULL,
              player_name      TEXT NOT NULL,
              category         TEXT NOT NULL,
              discovery_type   TEXT NOT NULL,
              discovery_object TEXT NOT NULL,
              achievement_text TEXT NOT NULL,
              discovery_date   TEXT NOT NULL,
              timestamp        INTEGER NOT NULL
            );
            """;

    private static final String INSERT = """
            INSERT OR IGNORE INTO discoveries
              (type_key, player_uuid, player_name, category,
               discovery_type, discovery_object, achievement_text,
               discovery_date, timestamp)
            VALUES (?,?,?,?,?,?,?,?,?);
            """;

    private static final String SELECT_ALL = """
            SELECT type_key, player_uuid, player_name, category,
                   discovery_type, discovery_object, achievement_text,
                   discovery_date, timestamp
            FROM discoveries
            ORDER BY timestamp ASC;
            """;

    private static final String EXISTS =
            "SELECT 1 FROM discoveries WHERE type_key = ? LIMIT 1;";

    private final File   dbFile;
    private final Logger log;
    private Connection   connection;

    public SqliteBackend(@NotNull File dataFolder, @NotNull Logger log) {
        this.dbFile = new File(dataFolder, "discoveries.db");
        this.log    = log;
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public void init() throws Exception {
        //noinspection ResultOfMethodCallIgnored
        dbFile.getParentFile().mkdirs();

        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        connection = DriverManager.getConnection(url);

        // Enable WAL for better write concurrency
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL;");
            st.execute("PRAGMA synchronous=NORMAL;");
            st.execute(CREATE_TABLE);
        }

        log.info("[Storage] SQLite initialised at " + dbFile.getPath());
    }

    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                log.warning("[Storage] Failed to close SQLite connection: " + e.getMessage());
            }
        }
    }

    // ─── Operations ───────────────────────────────────────────────────────────

    @Override
    public boolean hasDiscovery(@NotNull String typeKey) {
        try (PreparedStatement ps = connection.prepareStatement(EXISTS)) {
            ps.setString(1, typeKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.warning("[Storage] hasDiscovery error: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void saveDiscovery(@NotNull DiscoveryEntry entry) {
        try (PreparedStatement ps = connection.prepareStatement(INSERT)) {
            ps.setString(1, entry.getTypeKey());
            ps.setString(2, entry.getPlayerUuid().toString());
            ps.setString(3, entry.getPlayerName());
            ps.setString(4, entry.getCategory().name());
            ps.setString(5, entry.getDiscoveryType());
            ps.setString(6, entry.getDiscoveryObject());
            ps.setString(7, entry.getAchievementText());
            ps.setString(8, entry.getDate().toString());
            ps.setLong(9, entry.getTimestamp());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.severe("[Storage] Failed to save discovery '" + entry.getTypeKey() + "': " + e.getMessage());
        }
    }

    @Override
    @NotNull
    public List<DiscoveryEntry> loadAllDiscoveries() {
        List<DiscoveryEntry> list = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(SELECT_ALL)) {
            while (rs.next()) {
                DiscoveryEntry entry = fromResultSet(rs);
                if (entry != null) list.add(entry);
            }
        } catch (SQLException e) {
            log.severe("[Storage] Failed to load discoveries: " + e.getMessage());
        }
        return list;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private DiscoveryEntry fromResultSet(ResultSet rs) {
        try {
            String           typeKey     = rs.getString("type_key");
            UUID             uuid        = UUID.fromString(rs.getString("player_uuid"));
            String           name        = rs.getString("player_name");
            DiscoveryCategory category   = DiscoveryCategory.fromString(rs.getString("category"));
            String           discType    = rs.getString("discovery_type");
            String           discObject  = rs.getString("discovery_object");
            String           achText     = rs.getString("achievement_text");
            LocalDate        date        = LocalDate.parse(rs.getString("discovery_date"));
            long             ts          = rs.getLong("timestamp");

            return new DiscoveryEntry(typeKey, uuid, name, category, discType, discObject, achText, date, ts);
        } catch (Exception e) {
            log.warning("[Storage] Skipping malformed discovery row: " + e.getMessage());
            return null;
        }
    }

    /** Exposed for migration use only. */
    @NotNull
    public File getDbFile() { return dbFile; }
}
