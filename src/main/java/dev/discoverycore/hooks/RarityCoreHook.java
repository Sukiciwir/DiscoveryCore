package dev.discoverycore.hooks;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import dev.raritycore.api.RarityCoreAPI;
import dev.raritycore.rarity.Rarity;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class RarityCoreHook implements Listener, HofDataProvider {

    private final DiscoveryManager discoveryManager;
    private final HofManager hofManager;

    public RarityCoreHook(
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.discoveryManager = discoveryManager;
        this.hofManager = hofManager;

        hofManager.registerProvider(HofCategory.COLLECTION_MYTHIC, this);
        hofManager.registerProvider(HofCategory.COLLECTION_COMPLETION, new CompletionProvider());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        checkRarityItem(player, event.getItem().getItemStack());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) checkRarityItem(player, cursor);
    }

    private void checkRarityItem(Player player, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        try {
            if (!dev.raritycore.util.ItemUtil.isRarityItem(item)) return;
            Rarity rarity = Rarity.fromString(
                    dev.raritycore.util.ItemUtil.getRarity(item.getItemMeta()));
            if (rarity == null) return;

            String rarityName = rarity.name();
            discoveryManager.tryRecord(
                    player.getUniqueId(), player.getName(),
                    DiscoveryCategory.ITEMS,
                    "First " + rarityName + " Item",
                    rarityName + " Item",
                    "obtain their first <gradient:#c084fc:#818cf8>" + rarityName + "</gradient> item",
                    "FIRST_" + rarityName + "_ITEM");
        } catch (Throwable ignored) {}
    }

    @Override
    @NotNull
    public String getCategoryId() { return HofCategory.COLLECTION_MYTHIC.name(); }

    @Override
    @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();
        try {
            RarityCoreAPI api = RarityCoreAPI.get();
            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                if (!(op instanceof Player onlinePlayer)) continue;
                int count = api.getDiscoveryCount(onlinePlayer, Rarity.MYTHIC);
                if (count <= 0) continue;
                String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                entries.add(new HofEntry(0, op.getUniqueId(), name, count, count + " mythic", now));
            }
        } catch (Throwable ignored) {}

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }

    private class CompletionProvider implements HofDataProvider {
        @Override @NotNull
        public String getCategoryId() { return HofCategory.COLLECTION_COMPLETION.name(); }

        @Override @NotNull
        public List<HofEntry> fetchTop(int limit) {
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
                    entries.add(new HofEntry(0, op.getUniqueId(), name, pct,
                            String.format("%.1f%%", pct), now));
                }
            } catch (Throwable ignored) {}

            entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
            if (entries.size() > limit) entries = entries.subList(0, limit);
            for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
            return entries;
        }
    }
}