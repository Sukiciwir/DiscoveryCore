package dev.discoverycore.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Typed wrapper around {@code config.yml}.
 */
public final class MainConfig {

    // ─── Storage ──────────────────────────────────────────────────────────────
    private String  storageType;
    private boolean autoMigrate;

    // ─── Discovery ────────────────────────────────────────────────────────────
    private boolean             discoveryEnabled;
    private Set<String>         enabledDiscoveryCategories;

    // ─── Hall of Fame ─────────────────────────────────────────────────────────
    private int     hofRefreshIntervalMinutes;
    private int     hofEntriesPerLeaderboard;
    private boolean hofRecordChangeBroadcast;
    private int     hofRecordChangeCooldownSeconds;

    private final Map<String, HofCategoryConfig> hofCategoryConfigs = new HashMap<>();

    // ─── Broadcast ────────────────────────────────────────────────────────────
    private BroadcastConfig discoveryBroadcast;
    private BroadcastConfig hofBroadcast;

    // ─── GUI ──────────────────────────────────────────────────────────────────
    private Material borderMaterial;
    private boolean  showSkulls;

    // ─── Performance ──────────────────────────────────────────────────────────
    private boolean asyncRefresh;
    private int     maxPlayerScan;
    private long    refreshWarnMs;

    private final Logger log;

    public MainConfig(@NotNull Logger log) {
        this.log = log;
    }

    public void reload(@NotNull FileConfiguration cfg) {
        // Storage
        storageType = cfg.getString("storage.type", "SQLITE").toUpperCase();
        autoMigrate = cfg.getBoolean("storage.auto-migrate", true);

        // Discovery
        discoveryEnabled = cfg.getBoolean("discovery.enabled", true);
        enabledDiscoveryCategories = new java.util.HashSet<>();
        ConfigurationSection catSection = cfg.getConfigurationSection("discovery.categories");
        if (catSection != null) {
            for (String key : catSection.getKeys(false)) {
                if (catSection.getBoolean(key, true)) {
                    enabledDiscoveryCategories.add(key.toUpperCase());
                }
            }
        }

        // HoF
        hofRefreshIntervalMinutes     = Math.max(1, cfg.getInt("halloffame.refresh-interval-minutes", 5));
        hofEntriesPerLeaderboard      = Math.max(1, Math.min(50, cfg.getInt("halloffame.entries-per-leaderboard", 10)));
        hofRecordChangeBroadcast      = cfg.getBoolean("halloffame.record-change-broadcast", true);
        hofRecordChangeCooldownSeconds = cfg.getInt("halloffame.record-change-cooldown-seconds", 300);

        hofCategoryConfigs.clear();
        ConfigurationSection hofCatSec = cfg.getConfigurationSection("halloffame.categories");
        if (hofCatSec != null) {
            for (String key : hofCatSec.getKeys(false)) {
                ConfigurationSection cs = hofCatSec.getConfigurationSection(key);
                boolean enabled = cs.getBoolean("enabled", true);
                String displayName = cs.getString("display-name", key);
                String requiredHook = cs.getString("required-hook", "");
                Material icon = Material.PAPER;
                String matName = cs.getString("icon", "");
                if (!matName.isEmpty()) {
                    Material m = Material.matchMaterial(matName);
                    if (m != null) icon = m;
                }
                hofCategoryConfigs.put(key.toUpperCase(), new HofCategoryConfig(enabled, displayName, icon, requiredHook));
            }
        }

        // Broadcast
        discoveryBroadcast = loadBroadcastConfig(cfg.getConfigurationSection("broadcast.discovery"));
        hofBroadcast       = loadBroadcastConfig(cfg.getConfigurationSection("broadcast.halloffame"));

        // GUI
        String borderMatName = cfg.getString("gui.border-material", "BLACK_STAINED_GLASS_PANE");
        Material bm = Material.matchMaterial(borderMatName);
        borderMaterial = (bm != null) ? bm : Material.BLACK_STAINED_GLASS_PANE;
        showSkulls = cfg.getBoolean("gui.show-skulls", true);

        // Performance
        asyncRefresh  = cfg.getBoolean("performance.async-refresh", true);
        maxPlayerScan = cfg.getInt("performance.max-player-scan", 0);
        refreshWarnMs = cfg.getLong("performance.refresh-warn-ms", 500);
    }

    private BroadcastConfig loadBroadcastConfig(@Nullable ConfigurationSection cs) {
        if (cs == null) return new BroadcastConfig(true, true, false, false, false, "ENTITY_PLAYER_LEVELUP", 1f, 1f, 10, 60, 20);
        return new BroadcastConfig(
                cs.getBoolean("enabled", true),
                cs.getBoolean("chat", true),
                cs.getBoolean("title", false),
                cs.getBoolean("subtitle", false),
                cs.getBoolean("actionbar", true),
                cs.getString("sound", ""),
                (float) cs.getDouble("sound-volume", 1.0),
                (float) cs.getDouble("sound-pitch", 1.0),
                cs.getInt("title-fade-in", 10),
                cs.getInt("title-stay", 60),
                cs.getInt("title-fade-out", 20)
        );
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    public String  getStorageType()   { return storageType; }
    public boolean isAutoMigrate()    { return autoMigrate; }
    public boolean isDiscoveryEnabled() { return discoveryEnabled; }
    public Set<String> getEnabledDiscoveryCategories() { return enabledDiscoveryCategories; }
    public boolean isCategoryEnabled(String catName) {
        return discoveryEnabled && enabledDiscoveryCategories.contains(catName.toUpperCase());
    }
    public int  getHofRefreshIntervalMinutes()      { return hofRefreshIntervalMinutes; }
    public int  getHofEntriesPerLeaderboard()       { return hofEntriesPerLeaderboard; }
    public boolean isHofRecordChangeBroadcast()     { return hofRecordChangeBroadcast; }
    public int  getHofRecordChangeCooldownSeconds() { return hofRecordChangeCooldownSeconds; }
    public Map<String, HofCategoryConfig> getHofCategoryConfigs() { return hofCategoryConfigs; }
    public HofCategoryConfig getHofCategoryConfig(String key) {
        return hofCategoryConfigs.getOrDefault(key.toUpperCase(), new HofCategoryConfig(true, key, Material.PAPER, ""));
    }
    public BroadcastConfig getDiscoveryBroadcast() { return discoveryBroadcast; }
    public BroadcastConfig getHofBroadcast()       { return hofBroadcast; }
    public Material        getBorderMaterial()      { return borderMaterial; }
    public boolean         isShowSkulls()           { return showSkulls; }
    public boolean         isAsyncRefresh()         { return asyncRefresh; }
    public int             getMaxPlayerScan()       { return maxPlayerScan; }
    public long            getRefreshWarnMs()       { return refreshWarnMs; }

    // ─── Inner records ────────────────────────────────────────────────────────

    public record HofCategoryConfig(
            boolean enabled,
            String displayName,
            Material icon,
            String requiredHook) {}

    public record BroadcastConfig(
            boolean enabled,
            boolean chat,
            boolean title,
            boolean subtitle,
            boolean actionbar,
            String sound,
            float soundVolume,
            float soundPitch,
            int titleFadeIn,
            int titleStay,
            int titleFadeOut) {}
}
