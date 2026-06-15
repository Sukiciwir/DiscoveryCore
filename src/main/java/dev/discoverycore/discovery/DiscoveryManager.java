package dev.discoverycore.discovery;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.config.MainConfig;
import dev.discoverycore.storage.StorageBackend;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Core of the Discovery system.
 * V2.5: Acts as the memory of the server.
 */
public final class DiscoveryManager {

    private final DiscoveryCorePlugin plugin;
    private final MainConfig config;
    private final StorageBackend storage;
    private final Logger log;
    private final DiscoveryBridge bridge;

    private final Map<String, DiscoveryEntry> discoveries = new ConcurrentHashMap<>();
    private final Map<String, DiscoveryTypeDefinition> typeDefinitions = new ConcurrentHashMap<>();

    public DiscoveryManager(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull MainConfig config,
            @NotNull StorageBackend storage) {
        this.plugin = plugin;
        this.config = config;
        this.storage = storage;
        this.log = plugin.getLogger();
        this.bridge = new DiscoveryBridge(plugin);
    }

    public void load() {
        discoveries.clear();
        List<DiscoveryEntry> stored = storage.loadAllDiscoveries();
        for (DiscoveryEntry e : stored) {
            discoveries.put(e.getTypeKey(), e);
        }
        log.info("[Discovery] Loaded " + discoveries.size() + " discoveries from storage.");

        loadTypeDefinitions();
        log.info("[Discovery] " + typeDefinitions.size() + " type definitions loaded.");
    }

    private void loadTypeDefinitions() {
        typeDefinitions.clear();
        FileConfiguration catCfg = plugin.getCategoriesConfig();

        loadDefinitionSection(catCfg.getConfigurationSection("vanilla"));
        loadDefinitionSection(catCfg.getConfigurationSection("hooks.rarity"));
        loadDefinitionSection(catCfg.getConfigurationSection("hooks.fishing"));
        loadDefinitionSection(catCfg.getConfigurationSection("custom"));
    }

    private void loadDefinitionSection(@Nullable ConfigurationSection section) {
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            ConfigurationSection cs = section.getConfigurationSection(key);
            if (cs == null || !cs.getBoolean("enabled", true)) continue;

            String categoryStr = cs.getString("category", "CUSTOM");
            String displayName = cs.getString("display-name", key);
            String achieveText = cs.getString("achievement-text", key);
            String iconMat = cs.getString("icon", "PAPER");
            String rarityStr = cs.getString("rarity", "COMMON");
            int importance = cs.getInt("importance", 1);
            List<String> tags = cs.getStringList("tags");

            DiscoveryCategory cat = DiscoveryCategory.fromString(categoryStr);
            DiscoveryRarity rarity = DiscoveryRarity.fromString(rarityStr);

            typeDefinitions.put(key.toUpperCase(), new DiscoveryTypeDefinition(
                    key.toUpperCase(), cat, displayName, achieveText, iconMat, rarity, importance, tags));
        }
    }

    @NotNull
    public DiscoveryBuilder builder(@NotNull String typeKey) {
        return new DiscoveryBuilder(typeKey, this);
    }

    @NotNull
    Optional<DiscoveryEntry> commit(@NotNull DiscoveryBuilder b) {
        if (!config.isCategoryEnabled(b.category.getId())) return Optional.empty();
        if (discoveries.containsKey(b.typeKey)) return Optional.empty();

        synchronized (this) {
            if (discoveries.containsKey(b.typeKey)) return Optional.empty();
            if (storage.hasDiscovery(b.typeKey)) {
                List<DiscoveryEntry> fresh = storage.loadAllDiscoveries();
                fresh.forEach(e -> discoveries.putIfAbsent(e.getTypeKey(), e));
                return Optional.empty();
            }

            DiscoveryContext ctx = DiscoveryContext.gatherCurrentContext();
            
            // Gather witnesses if not explicitly provided
            List<UUID> witnesses = b.witnesses;
            if (witnesses.isEmpty()) {
                witnesses = Bukkit.getOnlinePlayers().stream()
                        .map(Player::getUniqueId)
                        .filter(id -> !id.equals(b.playerUuid))
                        .collect(Collectors.toList());
            }

            DiscoveryEntry entry = new DiscoveryEntry(
                    b.typeKey, b.playerUuid, b.playerName, b.category, b.rarity, b.importance,
                    b.series, b.sourcePlugin, b.tags, b.discoveryType, b.discoveryObject,
                    b.achievementText, b.quote, LocalDate.now(), System.currentTimeMillis(),
                    ctx, b.world, b.x, b.y, b.z, witnesses, b.metadata
            );

            storage.saveDiscovery(entry);
            discoveries.put(b.typeKey, entry);

            bridge.announceAndFire(entry);
            log.info("[Discovery] New discovery: " + b.typeKey + " by " + b.playerName);
            return Optional.of(entry);
        }
    }

    public boolean hasDiscovery(@NotNull String typeKey) {
        return discoveries.containsKey(typeKey.toUpperCase());
    }

    @Nullable
    public DiscoveryEntry getDiscovery(@NotNull String typeKey) {
        return discoveries.get(typeKey.toUpperCase());
    }

    @NotNull
    public List<DiscoveryEntry> getAllDiscoveries() {
        return discoveries.values().stream()
                .sorted(Comparator.comparingLong(DiscoveryEntry::getTimestamp).reversed())
                .toList();
    }

    public int getTotalCount() { return discoveries.size(); }

    public void registerTypeDefinition(@NotNull DiscoveryTypeDefinition def) {
        typeDefinitions.put(def.typeKey().toUpperCase(), def);
    }
    
    @Nullable
    public DiscoveryTypeDefinition getTypeDefinition(String key) {
        return typeDefinitions.get(key.toUpperCase());
    }

    public record DiscoveryTypeDefinition(
            String typeKey, DiscoveryCategory category, String displayName,
            String achievementText, String iconMaterial, DiscoveryRarity defaultRarity,
            int defaultImportance, List<String> defaultTags) {}

    // Builder Class
    public static class DiscoveryBuilder {
        private final String typeKey;
        private final DiscoveryManager manager;
        
        private UUID playerUuid;
        private String playerName;
        private DiscoveryCategory category = DiscoveryCategory.CUSTOM;
        private DiscoveryRarity rarity = DiscoveryRarity.COMMON;
        private int importance = 1;
        private String series = null;
        private String sourcePlugin = "UNKNOWN";
        private List<String> tags = new ArrayList<>();
        private String discoveryType = "Unknown";
        private String discoveryObject = "Unknown";
        private String achievementText = "discovered something";
        private String quote = null;
        private String world = null;
        private int x = 0, y = 0, z = 0;
        private List<UUID> witnesses = new ArrayList<>();
        private String metadata = "{}";

        private DiscoveryBuilder(String typeKey, DiscoveryManager manager) {
            this.typeKey = typeKey.toUpperCase();
            this.manager = manager;
            
            DiscoveryTypeDefinition def = manager.getTypeDefinition(this.typeKey);
            if (def != null) {
                this.category = def.category();
                this.discoveryType = def.displayName();
                this.achievementText = def.achievementText();
                this.rarity = def.defaultRarity();
                this.importance = def.defaultImportance();
                if (def.defaultTags() != null) this.tags.addAll(def.defaultTags());
            } else {
                this.discoveryType = this.typeKey;
            }
        }

        public DiscoveryBuilder player(UUID uuid, String name) {
            this.playerUuid = uuid;
            this.playerName = name;
            return this;
        }

        public DiscoveryBuilder category(DiscoveryCategory category) { this.category = category; return this; }
        public DiscoveryBuilder rarity(DiscoveryRarity rarity) { this.rarity = rarity; return this; }
        public DiscoveryBuilder importance(int importance) { this.importance = importance; return this; }
        public DiscoveryBuilder series(String series) { this.series = series; return this; }
        public DiscoveryBuilder sourcePlugin(String plugin) { this.sourcePlugin = plugin; return this; }
        public DiscoveryBuilder addTag(String tag) { this.tags.add(tag); return this; }
        public DiscoveryBuilder object(String object) { this.discoveryObject = object; return this; }
        public DiscoveryBuilder achievement(String text) { this.achievementText = text; return this; }
        public DiscoveryBuilder quote(String quote) { this.quote = quote; return this; }
        public DiscoveryBuilder location(String world, int x, int y, int z) {
            this.world = world; this.x = x; this.y = y; this.z = z; return this;
        }
        public DiscoveryBuilder metadata(String json) { this.metadata = json; return this; }

        public Optional<DiscoveryEntry> record() {
            if (playerUuid == null || playerName == null) throw new IllegalStateException("Player must be set");
            return manager.commit(this);
        }
    }
}
