package dev.discoverycore.hooks;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import dev.raritycore.api.RarityCoreAPI;
import dev.raritycore.rarity.RarityTier;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

public final class RarityCoreHook implements Listener {

    private final DiscoveryManager discoveryManager;
    private final HofManager hofManager;
    private int legendaryTierCache = 4; // Fallback

    public RarityCoreHook(
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.discoveryManager = discoveryManager;
        this.hofManager = hofManager;

        registerProviders();
    }

    private void registerProviders() {
        try {
            dev.raritycore.RarityCorePlugin rarityPlugin = (dev.raritycore.RarityCorePlugin) Bukkit.getPluginManager().getPlugin("RarityCore");
            if (rarityPlugin == null) return;

            RarityTier legendary = rarityPlugin.getRegistries().getRarities().get("legendary");
            if (legendary != null) {
                this.legendaryTierCache = legendary.getTier();
            }

            // Explicitly register our HoF providers according to HofCategory
            hofManager.registerProvider(HofCategory.COLLECTION_DIVINE, new RarityCountProvider(HofCategory.COLLECTION_DIVINE.name(), "divine"));
            hofManager.registerProvider(HofCategory.COLLECTION_ANCIENT, new RarityCountProvider(HofCategory.COLLECTION_ANCIENT.name(), "ancient"));
            hofManager.registerProvider(HofCategory.COLLECTION_LEGACY, new LegacyProvider(rarityPlugin.getDataFolder()));
            hofManager.registerProvider(HofCategory.COLLECTION_COMPLETION, new CompletionProvider());

        } catch (Throwable ignored) {}
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    // ─── Listeners ─────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        checkRarityItem(player, event.getItem().getItemStack());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            checkRarityItem(player, cursor);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        if (event.getCaught() instanceof org.bukkit.entity.Item dropped) {
            checkRarityItem(event.getPlayer(), dropped.getItemStack());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        for (ItemStack drop : event.getDrops()) {
            checkRarityItem(killer, drop);
        }
    }

    private void checkRarityItem(Player player, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        try {
            RarityCoreAPI api = RarityCoreAPI.get();
            if (!api.isRarityItem(item)) return;

            String rarityId = dev.raritycore.util.ItemUtil.getRarity(item.getItemMeta());
            if (rarityId == null) return;

            dev.raritycore.RarityCorePlugin rarityPlugin = (dev.raritycore.RarityCorePlugin) Bukkit.getPluginManager().getPlugin("RarityCore");
            if (rarityPlugin == null) return;

            RarityTier tier = rarityPlugin.getRegistries().getRarities().get(rarityId.toLowerCase());
            if (tier == null || tier.getTier() < legendaryTierCache) return;

            String rarityName = capitalize(tier.getId());
            discoveryManager.tryRecord(
                    player.getUniqueId(),
                    player.getName(),
                    DiscoveryCategory.ITEMS,
                    "First " + rarityName + " Item",
                    rarityName + " Item",
                    "obtain their first " + tier.getColor() + rarityName + "</color> item",
                    "FIRST_" + tier.getId().toUpperCase() + "_ITEM"
            );
                    
        } catch (Throwable ignored) {}
    }

    // ─── Providers ─────────────────────────────────────────────────────────────

    private static class RarityCountProvider implements HofDataProvider {
        private final String categoryId;
        private final String rarityId;

        public RarityCountProvider(String categoryId, String rarityId) {
            this.categoryId = categoryId;
            this.rarityId = rarityId;
        }

        @Override
        public @NotNull String getCategoryId() {
            return categoryId;
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            try {
                RarityCoreAPI api = RarityCoreAPI.get();
                for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                    if (!(op instanceof Player onlinePlayer)) continue;
                    int count = api.getDiscoveryCount(onlinePlayer, rarityId);
                    if (count <= 0) continue;
                    String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                    entries.add(new HofEntry(0, op.getUniqueId(), name, count, count + " items", now));
                }
            } catch (Throwable ignored) {}

            entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
            if (entries.size() > limit) entries = entries.subList(0, limit);
            for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
            return entries;
        }
    }

    private static class LegacyProvider implements HofDataProvider {
        private final File dataFolder;

        public LegacyProvider(File rarityCoreDataFolder) {
            this.dataFolder = rarityCoreDataFolder;
        }

        @Override
        public @NotNull String getCategoryId() {
            return "COLLECTION_LEGACY";
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            
            File dbFile = new File(new File(dataFolder, "data"), "items.db");
            if (!dbFile.exists()) return entries;

            String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
            String query = "SELECT current_master as player_name, COUNT(DISTINCT s.uuid) as legacy_count " +
                           "FROM item_stats s " +
                           "JOIN item_quality_history q ON s.uuid = q.uuid " +
                           "WHERE q.quality_id = 'quality_legacy' AND s.is_destroyed = 0 " +
                           "GROUP BY current_master " +
                           "ORDER BY legacy_count DESC " +
                           "LIMIT ?";

            try (Connection conn = DriverManager.getConnection(url);
                 PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setInt(1, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String name = rs.getString("player_name");
                        if (name == null || name.isEmpty()) name = "Unknown";
                        int count = rs.getInt("legacy_count");
                        
                        // Try to find UUID from name
                        UUID uuid = UUID.randomUUID();
                        OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(name);
                        if (op != null) uuid = op.getUniqueId();
                        else {
                            @SuppressWarnings("deprecation")
                            OfflinePlayer dep = Bukkit.getOfflinePlayer(name);
                            if (dep.hasPlayedBefore()) uuid = dep.getUniqueId();
                        }
                        
                        entries.add(new HofEntry(0, uuid, name, count, count + " legacy items", now));
                    }
                }
            } catch (Throwable ignored) {}

            // Sorting just in case
            entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
            for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
            return entries;
        }
    }

    private static class CompletionProvider implements HofDataProvider {
        @Override
        public @NotNull String getCategoryId() {
            return "COLLECTION_COMPLETION";
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            try {
                RarityCoreAPI api = RarityCoreAPI.get();
                int totalItems = api.getItemIds().size();
                if (totalItems == 0) return List.of();

                for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                    if (!(op instanceof Player onlinePlayer)) continue;
                    int discovered = api.getDiscovered(onlinePlayer).size();
                    if (discovered == 0) continue;
                    double pct = (double) discovered / totalItems * 100.0;
                    String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                    entries.add(new HofEntry(0, op.getUniqueId(), name, pct, String.format("%.1f%%", pct), now));
                }
            } catch (Throwable ignored) {}

            entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
            if (entries.size() > limit) entries = entries.subList(0, limit);
            for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
            return entries;
        }
    }
}