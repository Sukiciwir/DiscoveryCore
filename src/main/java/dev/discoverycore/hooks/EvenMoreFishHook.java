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

import java.util.*;

public final class EvenMoreFishHook implements Listener {

    private final DiscoveryManager discoveryManager;

    /*
     * Largest fish per player
     */
    private final Map<UUID, Double> largestFish = new HashMap<>();

    /*
     * Rare fish count per player
     */
    private final Map<UUID, Integer> rareFishCount = new HashMap<>();

    public EvenMoreFishHook(
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager
    ) {
        this.discoveryManager = discoveryManager;

        hofManager.registerProvider(
                HofCategory.FISHING_TOTAL,
                this::getFishingTotal
        );

        hofManager.registerProvider(
                HofCategory.FISHING_LARGEST,
                this::getLargestFish
        );

        hofManager.registerProvider(
                HofCategory.FISHING_RAREST,
                this::getRarestFish
        );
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
    }

    /*
     * TOTAL FISH CAUGHT
     */
    private List<HofEntry> getFishingTotal(int limit) {

        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Player player : org.bukkit.Bukkit.getOnlinePlayers()) {

            int caught = player.getStatistic(Statistic.FISH_CAUGHT);

            entries.add(
                    new HofEntry(
                            0,
                            player.getUniqueId(),
                            player.getName(),
                            caught,
                            caught + " fish",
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