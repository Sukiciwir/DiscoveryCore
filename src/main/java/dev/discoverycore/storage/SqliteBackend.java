package dev.discoverycore.storage;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryContext;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryRarity;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * SQLite storage backend. V2.5 Schema with lazy migration.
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
              timestamp        INTEGER NOT NULL,
              rarity           TEXT,
              importance       INTEGER,
              series           TEXT,
              source_plugin    TEXT,
              tags             TEXT,
              quote            TEXT,
              witnesses        TEXT,
              world            TEXT,
              loc_x            INTEGER,
              loc_y            INTEGER,
              loc_z            INTEGER,
              server_day       INTEGER,
              season           TEXT,
              world_event      TEXT,
              market_trend     TEXT,
              metadata         TEXT
            );
            """;

    private static final String INSERT = """
            INSERT OR REPLACE INTO discoveries
              (type_key, player_uuid, player_name, category,
               discovery_type, discovery_object, achievement_text,
               discovery_date, timestamp, rarity, importance, series, source_plugin, tags, quote,
               witnesses, world, loc_x, loc_y, loc_z, server_day, season, world_event, market_trend, metadata)
            VALUES (?,?,?,?,?,?,?,?,? ,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?);
            """;

    private static final String SELECT_ALL = "SELECT * FROM discoveries ORDER BY timestamp ASC;";

    private static final String EXISTS = "SELECT 1 FROM discoveries WHERE type_key = ? LIMIT 1;";

    private final File dbFile;
    private final Logger log;
    private Connection connection;

    public SqliteBackend(@NotNull File dataFolder, @NotNull Logger log) {
        this.dbFile = new File(dataFolder, "discoveries.db");
        this.log = log;
    }

    @Override
    public void init() throws Exception {
        dbFile.getParentFile().mkdirs();

        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        connection = DriverManager.getConnection(url);

        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL;");
            st.execute("PRAGMA synchronous=NORMAL;");
            st.execute(CREATE_TABLE);
        }

        migrateSchema();

        log.info("[Storage] SQLite initialised at " + dbFile.getPath());
    }

    private void migrateSchema() {
        // Idempotent migration for V2.5 fields
        String[] newColumns = {
                "rarity TEXT", "importance INTEGER", "series TEXT", "source_plugin TEXT",
                "tags TEXT", "quote TEXT", "witnesses TEXT", "world TEXT",
                "loc_x INTEGER", "loc_y INTEGER", "loc_z INTEGER", "server_day INTEGER",
                "season TEXT", "world_event TEXT", "market_trend TEXT", "metadata TEXT"
        };

        try (Statement st = connection.createStatement()) {
            for (String col : newColumns) {
                try {
                    st.execute("ALTER TABLE discoveries ADD COLUMN " + col + ";");
                } catch (SQLException ignored) {
                    // Column already exists
                }
            }
        } catch (SQLException e) {
            log.warning("[Storage] Migration issue: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        if (connection != null) {
            try { connection.close(); } catch (SQLException ignored) {}
        }
    }

    @Override
    public boolean hasDiscovery(@NotNull String typeKey) {
        try (PreparedStatement ps = connection.prepareStatement(EXISTS)) {
            ps.setString(1, typeKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) { return false; }
    }

    @Override
    public void saveDiscovery(@NotNull DiscoveryEntry entry) {
        try (PreparedStatement ps = connection.prepareStatement(INSERT)) {
            ps.setString(1, entry.getTypeKey());
            ps.setString(2, entry.getPlayerUuid().toString());
            ps.setString(3, entry.getPlayerName());
            ps.setString(4, entry.getCategory().getId());
            ps.setString(5, entry.getDiscoveryType());
            ps.setString(6, entry.getDiscoveryObject());
            ps.setString(7, entry.getAchievementText());
            ps.setString(8, entry.getDate().toString());
            ps.setLong(9, entry.getTimestamp());
            
            ps.setString(10, entry.getRarity().name());
            ps.setInt(11, entry.getImportance());
            ps.setString(12, entry.getSeries());
            ps.setString(13, entry.getSourcePlugin());
            ps.setString(14, String.join(",", entry.getTags()));
            ps.setString(15, entry.getQuote());
            
            String witStr = entry.getWitnesses().stream().map(UUID::toString).collect(Collectors.joining(","));
            ps.setString(16, witStr);
            ps.setString(17, entry.getWorld());
            ps.setInt(18, entry.getX());
            ps.setInt(19, entry.getY());
            ps.setInt(20, entry.getZ());
            
            DiscoveryContext ctx = entry.getContext();
            ps.setInt(21, ctx.getServerDay());
            ps.setString(22, ctx.getSeason());
            ps.setString(23, ctx.getWorldEvent());
            ps.setString(24, ctx.getMarketTrend());
            ps.setString(25, entry.getMetadata());

            ps.executeUpdate();
        } catch (SQLException e) {
            log.severe("[Storage] Failed to save discovery: " + e.getMessage());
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

    private DiscoveryEntry fromResultSet(ResultSet rs) {
        try {
            String typeKey = rs.getString("type_key");
            UUID uuid = UUID.fromString(rs.getString("player_uuid"));
            String name = rs.getString("player_name");
            DiscoveryCategory category = DiscoveryCategory.fromString(rs.getString("category"));
            String discType = rs.getString("discovery_type");
            String discObject = rs.getString("discovery_object");
            String achText = rs.getString("achievement_text");
            LocalDate date = LocalDate.parse(rs.getString("discovery_date"));
            long ts = rs.getLong("timestamp");

            // Safe parsing with defaults
            String rarityStr = rs.getString("rarity");
            DiscoveryRarity rarity = rarityStr != null ? DiscoveryRarity.fromString(rarityStr) : DiscoveryRarity.COMMON;
            
            int importance = rs.getInt("importance");
            if (rs.wasNull()) importance = 1;
            
            String series = rs.getString("series");
            String sourcePlugin = rs.getString("source_plugin");
            if (sourcePlugin == null) sourcePlugin = "UNKNOWN";

            String tagsStr = rs.getString("tags");
            List<String> tags = tagsStr != null && !tagsStr.isEmpty() ? Arrays.asList(tagsStr.split(",")) : new ArrayList<>();

            String quote = rs.getString("quote");
            
            String witStr = rs.getString("witnesses");
            List<UUID> witnesses = new ArrayList<>();
            if (witStr != null && !witStr.isEmpty()) {
                for (String w : witStr.split(",")) witnesses.add(UUID.fromString(w));
            }

            String world = rs.getString("world");
            int x = rs.getInt("loc_x");
            int y = rs.getInt("loc_y");
            int z = rs.getInt("loc_z");

            int serverDay = rs.getInt("server_day");
            if (rs.wasNull()) serverDay = 1;
            String season = rs.getString("season");
            String worldEvent = rs.getString("world_event");
            String marketTrend = rs.getString("market_trend");
            
            DiscoveryContext ctx = new DiscoveryContext(serverDay, season, worldEvent, marketTrend);

            String metadata = rs.getString("metadata");
            if (metadata == null) metadata = "{}";

            return new DiscoveryEntry(typeKey, uuid, name, category, rarity, importance, series, sourcePlugin, tags,
                    discType, discObject, achText, quote, date, ts, ctx, world, x, y, z, witnesses, metadata);

        } catch (Exception e) {
            log.warning("[Storage] Skipping malformed row: " + e.getMessage());
            return null;
        }
    }
}
