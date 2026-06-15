package dev.discoverycore.hooks;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.halls.TownHallManager;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class TownyHook {

    public TownyHook(@NotNull DiscoveryCorePlugin plugin, @NotNull TownHallManager townHall) {
        if (Bukkit.getPluginManager().getPlugin("Towny") == null) return;

        plugin.getLogger().info("[Hook] Towny: connected. Injecting into Town Hall.");

        townHall.addDataProvider(() -> {
            List<HallEntry> entries = new ArrayList<>();
            TownyAPI api = TownyAPI.getInstance();
            
            if (api != null) {
                for (Town town : api.getTowns()) {
                    if (town.getMayor() != null) {
                        int size = town.getNumTownBlocks();
                        if (size > 0) {
                            entries.add(new HallEntry(
                                    town.getMayor().getUUID(),
                                    town.getName() + " (Mayor " + town.getMayor().getName() + ")",
                                    size,
                                    size + " blocks",
                                    "Town Size"
                            ));
                        }
                    }
                }
                for (Nation nation : api.getNations()) {
                    if (nation.getKing() != null) {
                        int size = nation.getNumTownblocks();
                        if (size > 0) {
                            entries.add(new HallEntry(
                                    nation.getKing().getUUID(),
                                    nation.getName() + " (King " + nation.getKing().getName() + ")",
                                    size,
                                    size + " blocks",
                                    "Nation Size"
                            ));
                        }
                    }
                }
            }
            return entries;
        });
    }
}
