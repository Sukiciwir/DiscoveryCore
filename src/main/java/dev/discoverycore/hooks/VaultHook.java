package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.MuseumHall;
import dev.discoverycore.halloffame.halls.WealthHallManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class VaultHook {

    private Economy economy;

    public VaultHook(@NotNull DiscoveryCorePlugin plugin, @NotNull WealthHallManager wealthHall) {
        if (!setupEconomy()) {
            plugin.getLogger().warning("[Hook] Vault: No Economy provider found.");
            return;
        }

        plugin.getLogger().info("[Hook] Vault: connected. Injecting into Wealth Hall.");

        wealthHall.addDataProvider(() -> {
            List<HallEntry> entries = new ArrayList<>();
            // Since Vault has no native getTopBalances, we'd have to iterate all players.
            // This is very slow for large servers. For demonstration, we just return empty,
            // or we rely on the specific economy plugin's native API via other hooks.
            // However, if we must:
            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                if (op.hasPlayedBefore() && op.getName() != null) {
                    double bal = economy.getBalance(op);
                    if (bal > 0) {
                        entries.add(new HallEntry(
                                op.getUniqueId(),
                                op.getName(),
                                bal,
                                economy.format(bal),
                                "Vault Balance"
                        ));
                    }
                }
            }
            return entries;
        });
    }

    private boolean setupEconomy() {
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }
}
