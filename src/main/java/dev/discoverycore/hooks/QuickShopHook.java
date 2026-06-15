package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.halls.MerchantHallManager;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class QuickShopHook {

    public QuickShopHook(@NotNull DiscoveryCorePlugin plugin, @NotNull MerchantHallManager merchantHall) {
        if (Bukkit.getPluginManager().getPlugin("QuickShop") == null) return;

        plugin.getLogger().info("[Hook] QuickShop: connected. Injecting into Merchant Hall.");

        merchantHall.addDataProvider(() -> {
            List<HallEntry> entries = new ArrayList<>();
            // QuickShop Hikari doesn't provide an easy way to get total sales per player without parsing the DB.
            // A true implementation would hook into ShopPurchaseEvent and maintain its own cache
            // or query the QuickShop DatabaseManager. For now, it's a stub.
            return entries;
        });
    }
}
