package dev.discoverycore.hooks;

import com.oheers.fish.api.events.EMFFishCaughtEvent;
import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import dev.discoverycore.DiscoveryCorePlugin;

import java.util.*;

public final class EvenMoreFishHook implements Listener {

    private final DiscoveryManager discoveryManager;
    private final DiscoveryCorePlugin plugin;

    /*
     * Largest fish per player
     */
    private final Map<UUID, Double> largestFish = new HashMap<>();

    /*
     * Rare fish count per player
     */
    /*
     * Rare fish count per player
     */
    private final Map<UUID, Integer> rareFishCount = new HashMap<>();

    /*
     * Total fish count per player
     */
    private final Map<UUID, Integer> totalFishCount = new HashMap<>();

    public EvenMoreFishHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager
    ) {
        this.plugin = plugin;
        this.discoveryManager = discoveryManager;

        hofManager.registerProvider(
                HofCategory.FISHING_TOTAL,
                new dev.discoverycore.halloffame.HofDataProvider() {
                    @Override
                    public @NotNull String getCategoryId() { return "fishing_total"; }
                    @Override
                    public @NotNull List<HofEntry> fetchTop(int limit) { return getFishingTotal(limit); }
                }
        );

        hofManager.registerProvider(
                HofCategory.FISHING_LARGEST,
                new dev.discoverycore.halloffame.HofDataProvider() {
                    @Override
                    public @NotNull String getCategoryId() { return "fishing_largest"; }
                    @Override
                    public @NotNull List<HofEntry> fetchTop(int limit) { return getLargestFish(limit); }
                }
        );

        hofManager.registerProvider(
                HofCategory.FISHING_RAREST,
                new dev.discoverycore.halloffame.HofDataProvider() {
                    @Override
                    public @NotNull String getCategoryId() { return "fishing_rarest"; }
                    @Override
                    public @NotNull List<HofEntry> fetchTop(int limit) { return getRarestFish(limit); }
                }
        );

        loadData();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFishCatch(EMFFishCaughtEvent event) {

        Player player = event.getPlayer();

        discoveryManager.tryRecord(
                player.getUniqueId(),
                player.getName(),
                DiscoveryCategory.FISHING,
                "First Fish Caught",
                "Fish",
                "catch their first fish",
                "FIRST_FISH_CAUGHT"
        );

        // largest fish
        float length = event.getFish().getLength();

        largestFish.merge(
                player.getUniqueId(),
                (double) length,
                Math::max
        );

        // rarity
        String rarity = event.getFish()
                .getRarity()
                .getId()
                .toLowerCase();

        if (
                rarity.contains("rare")
                        || rarity.contains("epic")
                        || rarity.contains("legendary")
                        || rarity.contains("mythic")
        ) {

            rareFishCount.merge(
                    player.getUniqueId(),
                    1,
                    Integer::sum
            );
        }

        // update total
        totalFishCount.put(player.getUniqueId(), player.getStatistic(Statistic.FISH_CAUGHT));
    }

    public void loadData() {
        java.io.File file = new java.io.File(plugin.getDataFolder(), "data/emf_stats.yml");
        if (!file.exists()) return;
        org.bukkit.configuration.file.FileConfiguration config = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);

        org.bukkit.configuration.ConfigurationSection largest = config.getConfigurationSection("largest_fish");
        if (largest != null) {
            for (String key : largest.getKeys(false)) {
                try {
                    largestFish.put(UUID.fromString(key), largest.getDouble(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        org.bukkit.configuration.ConfigurationSection rare = config.getConfigurationSection("rare_fish");
        if (rare != null) {
            for (String key : rare.getKeys(false)) {
                try {
                    rareFishCount.put(UUID.fromString(key), rare.getInt(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        org.bukkit.configuration.ConfigurationSection total = config.getConfigurationSection("total_fish");
        if (total != null) {
            for (String key : total.getKeys(false)) {
                try {
                    totalFishCount.put(UUID.fromString(key), total.getInt(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    public void saveData() {
        java.io.File file = new java.io.File(plugin.getDataFolder(), "data/emf_stats.yml");
        file.getParentFile().mkdirs();
        org.bukkit.configuration.file.FileConfiguration config = new org.bukkit.configuration.file.YamlConfiguration();

        org.bukkit.configuration.ConfigurationSection largest = config.createSection("largest_fish");
        for (Map.Entry<UUID, Double> entry : largestFish.entrySet()) largest.set(entry.getKey().toString(), entry.getValue());

        org.bukkit.configuration.ConfigurationSection rare = config.createSection("rare_fish");
        for (Map.Entry<UUID, Integer> entry : rareFishCount.entrySet()) rare.set(entry.getKey().toString(), entry.getValue());

        org.bukkit.configuration.ConfigurationSection total = config.createSection("total_fish");
        for (Map.Entry<UUID, Integer> entry : totalFishCount.entrySet()) total.set(entry.getKey().toString(), entry.getValue());

        try {
            config.save(file);
        } catch (java.io.IOException e) {
            plugin.getLogger().severe("[EvenMoreFishHook] Failed to save stats: " + e.getMessage());
        }
    }

    /*
     * TOTAL FISH CAUGHT
     */
    private List<HofEntry> getFishingTotal(int limit) {

        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Integer> entry : totalFishCount.entrySet()) {
            String name = Objects.requireNonNull(org.bukkit.Bukkit.getOfflinePlayer(entry.getKey())).getName();
            if (name == null) name = "Unknown";
            
            entries.add(
                    new HofEntry(
                            0,
                            entry.getKey(),
                            name,
                            entry.getValue(),
                            entry.getValue() + " fish",
                            now
                    )
            );
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());

        if (entries.size() > limit)
            entries = entries.subList(0, limit);

        for (int i = 0; i < entries.size(); i++)
            entries.get(i).setRank(i + 1);

        return entries;
    }

    /*
     * LARGEST FISH
     */
    private List<HofEntry> getLargestFish(int limit) {

        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Double> entry : largestFish.entrySet()) {

            String name = Objects.requireNonNull(
                    org.bukkit.Bukkit.getOfflinePlayer(entry.getKey()).getName()
            );

            entries.add(
                    new HofEntry(
                            0,
                            entry.getKey(),
                            name,
                            entry.getValue(),
                            String.format("%.2f cm", entry.getValue()),
                            now
                    )
            );
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());

        if (entries.size() > limit)
            entries = entries.subList(0, limit);

        for (int i = 0; i < entries.size(); i++)
            entries.get(i).setRank(i + 1);

        return entries;
    }

    /*
     * MOST RARE FISH
     */
    private List<HofEntry> getRarestFish(int limit) {

        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Integer> entry : rareFishCount.entrySet()) {

            String name = Objects.requireNonNull(
                    org.bukkit.Bukkit.getOfflinePlayer(entry.getKey()).getName()
            );

            entries.add(
                    new HofEntry(
                            0,
                            entry.getKey(),
                            name,
                            entry.getValue(),
                            entry.getValue() + " rare fish",
                            now
                    )
            );
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());

        if (entries.size() > limit)
            entries = entries.subList(0, limit);

        for (int i = 0; i < entries.size(); i++)
            entries.get(i).setRank(i + 1);

        return entries;
    }
}