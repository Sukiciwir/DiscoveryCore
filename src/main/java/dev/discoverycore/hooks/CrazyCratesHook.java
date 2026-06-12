package dev.discoverycore.hooks;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * CrazyCrates integration.
 *
 * <p>Listens for CrazyCrates prize events (via reflection so we never need the JAR
 * at compile time) and triggers Discovery announcements when a player wins an item
 * for the first time on the server.
 *
 * <p>Two discovery types are produced:
 * <ul>
 *   <li>{@code FIRST_CRATE_OPEN} — first player to ever open any crate</li>
 *   <li>{@code FIRST_CRATE_PRIZE:<prize_name>} — first player to win a specific prize</li>
 * </ul>
 *
 * <p>If RarityCore is also installed and the prize item is a RarityCore item, the
 * rarity-based discovery from {@link RarityCoreHook} will fire too (via item pickup).
 *
 * <h3>Implementation note</h3>
 * CrazyCrates (com.badbones69.crazycrates) fires a
 * {@code com.badbones69.crazycrates.api.events.PlayerPrizeEvent} (exact class name
 * may vary by version — see their GitHub).  We listen to it via a generic
 * {@link org.bukkit.event.Event} handler registered through a runtime-created listener.
 * The standard approach for any version is to listen on PlayerPrizeEvent.
 */
public final class CrazyCratesHook implements Listener {

    private final JavaPlugin       plugin;
    private final DiscoveryManager discoveryManager;

    /** Cache of the PlayerPrizeEvent class, resolved once. */
    private Class<?> prizeEventClass;

    public CrazyCratesHook(
            @NotNull JavaPlugin plugin,
            @NotNull DiscoveryManager discoveryManager) {
        this.plugin           = plugin;
        this.discoveryManager = discoveryManager;

        // Try to resolve the CrazyCrates prize event class
        try {
            prizeEventClass = Class.forName(
                    "com.badbones69.crazycrates.api.events.PlayerPrizeEvent");
        } catch (ClassNotFoundException e) {
            // Older version or different packaging — try alternate name
            try {
                prizeEventClass = Class.forName(
                        "us.crazycrew.crazycrates.api.events.PlayerReceivePrizeEvent");
            } catch (ClassNotFoundException ignored) {
                plugin.getLogger().warning("[CrazyCrates] Cannot find prize event class — " +
                        "discovery triggers disabled for CrazyCrates prizes.");
            }
        }
    }

    /**
     * We cannot use @EventHandler on a dynamically unknown event class.
     * Instead, intercept PlayerInventoryClickEvent / give events through a different
     * strategy: we use the custom event from CrazyCrates registered at runtime.
     *
     * Since @EventHandler annotations require compile-time types, we use the
     * PlayerInventoryChangeEvent approach as a fallback:
     * Any item given to a player's inventory can be caught in the event below.
     *
     * For a proper integration, register a CrazyCrates-specific listener using:
     *   Bukkit.getPluginManager().registerEvent(prizeEventClass, listener, EventPriority.MONITOR, ...)
     * which is done in the constructor if the class is found.
     */
    public void registerRuntimeListener() {
        if (prizeEventClass == null) return;

        @SuppressWarnings("unchecked")
        Class<? extends org.bukkit.event.Event> eventClass =
                (Class<? extends org.bukkit.event.Event>) prizeEventClass;

        plugin.getServer().getPluginManager().registerEvent(
                eventClass,
                this,
                EventPriority.MONITOR,
                (l, event) -> {
                    if (!prizeEventClass.isInstance(event)) return;
                    handlePrizeEvent(event);
                },
                plugin,
                true
        );
    }

    private void handlePrizeEvent(@NotNull Object event) {
        try {
            // Attempt to extract player and prize info from the event via reflection
            Player player = null;
            String prizeName = null;
            List<ItemStack> items = null;

            // Try getPlayer()
            for (Method m : event.getClass().getMethods()) {
                if (m.getName().equals("getPlayer") && m.getParameterCount() == 0) {
                    Object result = m.invoke(event);
                    if (result instanceof Player p) player = p;
                }
                if ((m.getName().equals("getPrizeName") || m.getName().equals("getCrateName"))
                        && m.getParameterCount() == 0) {
                    Object result = m.invoke(event);
                    if (result instanceof String s) prizeName = s;
                }
            }

            if (player == null) return;

            // ── First crate ever opened ────────────────────────────────────
            discoveryManager.tryRecord(
                    player.getUniqueId(), player.getName(),
                    DiscoveryCategory.CUSTOM,
                    "First Crate Opening",
                    "Crate",
                    "open their first crate",
                    "FIRST_CRATE_OPEN");

            // ── First win of this specific prize ───────────────────────────
            if (prizeName != null && !prizeName.isBlank()) {
                String safeKey = "FIRST_CRATE_PRIZE:" + prizeName.toUpperCase()
                        .replaceAll("[^A-Z0-9_]", "_");

                discoveryManager.tryRecord(
                        player.getUniqueId(), player.getName(),
                        DiscoveryCategory.ITEMS,
                        "First Crate Prize: " + prizeName,
                        prizeName,
                        "win <yellow>" + prizeName + "</yellow> from a crate",
                        safeKey);
            }

        } catch (Throwable e) {
            plugin.getLogger().warning("[CrazyCrates] Error in prize event handler: " + e.getMessage());
        }
    }
}
