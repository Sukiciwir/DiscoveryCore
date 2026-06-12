package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Vault Economy hook — provides the {@code ECONOMY_BALANCE} leaderboard.
 */
public final class VaultHook implements HofDataProvider {

    private final JavaPlugin plugin;
    private Economy economy;

    public VaultHook(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        RegisteredServiceProvider<Economy> rsp =
                plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) economy = rsp.getProvider();
    }

    public boolean isReady() { return economy != null; }

    @Override
    @NotNull
    public String getCategoryId() { return HofCategory.ECONOMY_BALANCE.name(); }

    @Override
    @NotNull
    public List<HofEntry> fetchTop(int limit) {
        if (economy == null) return List.of();

        OfflinePlayer[] players = Bukkit.getOfflinePlayers();
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (OfflinePlayer op : players) {
            if (!economy.hasAccount(op)) continue;
            double balance = economy.getBalance(op);
            if (balance < 0) continue;
            String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
            entries.add(new HofEntry(0, op.getUniqueId(), name, balance,
                    economy.format(balance), now));
        }

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);

        // Assign ranks
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
