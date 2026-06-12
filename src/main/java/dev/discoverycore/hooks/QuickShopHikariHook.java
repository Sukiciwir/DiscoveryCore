package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * Hook for QuickShop-Hikari.
 *
 * Provides Hall of Fame leaderboards based on shop statistics.
 */
public class QuickShopHikariHook {

    private final DiscoveryCorePlugin plugin;
    private final HofManager hofManager;

    public QuickShopHikariHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull HofManager hofManager
    ) {

        this.plugin = plugin;
        this.hofManager = hofManager;

        registerProviders();
    }

    private void registerProviders() {

        // Most transactions
        hofManager.registerProvider(
                HofCategory.ECONOMY_TRANSACTIONS,
                new QuickShopTransactionProvider()
        );

        // Highest sales
        hofManager.registerProvider(
                HofCategory.ECONOMY_SHOP_SALES,
                new QuickShopSalesProvider()
        );
    }

    // ─────────────────────────────────────────────────────────────
    // Providers
    // ─────────────────────────────────────────────────────────────

    private final class QuickShopTransactionProvider
            implements dev.discoverycore.halloffame.HofDataProvider {

        @Override
        public @NotNull String getCategoryId() {
            return "quickshop_transactions";
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {

            // TODO implement QuickShop API

            return Collections.emptyList();
        }
    }

    private final class QuickShopSalesProvider
            implements dev.discoverycore.halloffame.HofDataProvider {

        @Override
        public @NotNull String getCategoryId() {
            return "quickshop_sales";
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {

            // TODO implement QuickShop API

            return Collections.emptyList();
        }
    }
}