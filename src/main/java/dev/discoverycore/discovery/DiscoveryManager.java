package dev.discoverycore.discovery;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.broadcast.BroadcastManager;
import dev.discoverycore.config.MainConfig;
import dev.discoverycore.storage.StorageBackend;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Core of the Discovery system.
 *
 * <p>Maintains an in-memory set of already-recorded type keys for O(1) lookup.
 * All write operations delegate to the {@link StorageBackend}.
 *
 * <p>Thread-safe: {@link #tryRecord} may be called from any thread.
 */
public final class DiscoveryManager {

    private final DiscoveryCorePlugin plugin;
    private final MainConfig          config;
    private final StorageBackend      storage;
    private final Logger              log;

    /** In-memory index: typeKey → entry (fast lookups). */
    private final Map<String, DiscoveryEntry> discoveries = new ConcurrentHashMap<>();

    /** Loaded type definitions from categories.yml */
    private final Map<String, DiscoveryTypeDefinition> typeDefinitions = new ConcurrentHashMap<>();

    private BroadcastManager broadcastManager;

    public DiscoveryManager(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull MainConfig config,
            @NotNull StorageBackend storage) {
        this.plugin  = plugin;
        this.config  = config;
        this.storage = storage;
        this.log     = plugin.getLogger();
    }

    public void setBroadcastManager(@NotNull BroadcastManager broadcastManager) {
        this.broadcastManager = broadcastManager;
    }

    // ─── Startup ──────────────────────────────────────────────────────────────

    /**
     * Load all persisted discoveries into memory and load type definitions.
     * Call once during plugin enable.
     */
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
            if (cs == null) continue;
            if (!cs.getBoolean("enabled", true)) continue;

            String categoryStr  = cs.getString("category", "CUSTOM");
            String displayName  = cs.getString("display-name", key);
            String achieveText  = cs.getString("achievement-text", key);
            String iconMat      = cs.getString("icon", "PAPER");

            DiscoveryCategory cat = DiscoveryCategory.fromString(categoryStr);
            typeDefinitions.put(key.toUpperCase(), new DiscoveryTypeDefinition(
                    key.toUpperCase(), cat, displayName, achieveText, iconMat));
        }
    }

    // ─── Core API ─────────────────────────────────────────────────────────────

    /**
     * Attempt to record a discovery.
     *
     * <p>If a discovery with {@code typeKey} already exists, returns {@link Optional#empty()}.
     * Otherwise, persists the discovery, broadcasts it and returns the new entry.
     *
     * @param playerUuid     discoverer UUID
     * @param playerName     discoverer name
     * @param category       broad category
     * @param discoveryType  human-readable type label
     * @param discoveryObject specific item/boss/etc.
     * @param achievementText broadcast verb phrase ("slay the Ender Dragon")
     * @param typeKey        unique key for this discovery type
     * @return the new entry, or empty if already recorded
     */
    @NotNull
    public Optional<DiscoveryEntry> tryRecord(
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull DiscoveryCategory category,
            @NotNull String discoveryType,
            @NotNull String discoveryObject,
            @NotNull String achievementText,
            @NotNull String typeKey) {

        if (!config.isCategoryEnabled(category)) return Optional.empty();
        if (discoveries.containsKey(typeKey)) return Optional.empty();

        // Double-check storage (handles edge case of two simultaneous events)
        synchronized (this) {
            if (discoveries.containsKey(typeKey)) return Optional.empty();
            if (storage.hasDiscovery(typeKey)) {
                // Another thread beat us — reload from storage
                List<DiscoveryEntry> fresh = storage.loadAllDiscoveries();
                fresh.forEach(e -> discoveries.putIfAbsent(e.getTypeKey(), e));
                return Optional.empty();
            }

            DiscoveryEntry entry = new DiscoveryEntry(
                    typeKey, playerUuid, playerName, category,
                    discoveryType, discoveryObject, achievementText);

            storage.saveDiscovery(entry);
            discoveries.put(typeKey, entry);

            // Broadcast on the main thread
            if (broadcastManager != null) {
                plugin.getServer().getScheduler().runTask(plugin, () ->
                        broadcastManager.broadcastDiscovery(entry));
            }

            log.info("[Discovery] New discovery: " + typeKey + " by " + playerName);
            return Optional.of(entry);
        }
    }

    /** Convenience overload using type definition from categories.yml. */
    @NotNull
    public Optional<DiscoveryEntry> tryRecord(
            @NotNull UUID playerUuid,
            @NotNull String playerName,
            @NotNull String typeKey) {

        DiscoveryTypeDefinition def = typeDefinitions.get(typeKey.toUpperCase());
        if (def == null) {
            // Auto-create a minimal definition
            def = new DiscoveryTypeDefinition(
                    typeKey, DiscoveryCategory.CUSTOM, typeKey, typeKey, "PAPER");
        }
        return tryRecord(playerUuid, playerName,
                def.category(), def.displayName(), typeKey, def.achievementText(), typeKey);
    }

    // ─── Queries ──────────────────────────────────────────────────────────────

    public boolean hasDiscovery(@NotNull String typeKey) {
        return discoveries.containsKey(typeKey.toUpperCase());
    }

    @Nullable
    public DiscoveryEntry getDiscovery(@NotNull String typeKey) {
        return discoveries.get(typeKey.toUpperCase());
    }

    /** All discoveries, sorted newest first. */
    @NotNull
    public List<DiscoveryEntry> getAllDiscoveries() {
        return discoveries.values().stream()
                .sorted(Comparator.comparingLong(DiscoveryEntry::getTimestamp).reversed())
                .toList();
    }

    /** Discoveries filtered by category, sorted newest first. */
    @NotNull
    public List<DiscoveryEntry> getDiscoveries(@NotNull DiscoveryCategory category) {
        return getAllDiscoveries().stream()
                .filter(e -> e.getCategory() == category)
                .toList();
    }

    public int getTotalCount() { return discoveries.size(); }

    public int getUniqueDiscovererCount() {
        return (int) discoveries.values().stream()
                .map(DiscoveryEntry::getPlayerUuid)
                .distinct()
                .count();
    }

    @NotNull
    public Map<String, DiscoveryTypeDefinition> getTypeDefinitions() {
        return Collections.unmodifiableMap(typeDefinitions);
    }

    /** Register a type definition programmatically (from hooks / API). */
    public void registerTypeDefinition(@NotNull DiscoveryTypeDefinition def) {
        typeDefinitions.put(def.typeKey().toUpperCase(), def);
    }

    // ─── Inner record ─────────────────────────────────────────────────────────

    public record DiscoveryTypeDefinition(
            String typeKey,
            DiscoveryCategory category,
            String displayName,
            String achievementText,
            String iconMaterial) {}
}
