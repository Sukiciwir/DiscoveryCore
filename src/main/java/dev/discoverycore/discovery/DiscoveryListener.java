package dev.discoverycore.discovery;

import dev.discoverycore.DiscoveryCorePlugin;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * Listens for vanilla Bukkit events and triggers built-in discoveries.
 *
 * <p>Additional hook-based discoveries are registered by {@link dev.discoverycore.hooks.HookManager}.
 */
public final class DiscoveryListener implements Listener {

    /** Netherite armor materials — checked for "Full set" achievement. */
    private static final Set<Material> NETHERITE_ARMOR = EnumSet.of(
            Material.NETHERITE_HELMET,
            Material.NETHERITE_CHESTPLATE,
            Material.NETHERITE_LEGGINGS,
            Material.NETHERITE_BOOTS
    );

    private final DiscoveryCorePlugin plugin;
    private final DiscoveryManager    manager;

    public DiscoveryListener(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager manager) {
        this.plugin  = plugin;
        this.manager = manager;
    }

    // ─── Boss Kills ───────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        EntityType type = event.getEntityType();
        switch (type) {
            case ENDER_DRAGON ->
                manager.builder("FIRST_DRAGON_KILL").player(killer.getUniqueId(), killer.getName()).record();
            case WITHER ->
                manager.builder("FIRST_WITHER_KILL").player(killer.getUniqueId(), killer.getName()).record();
            case ELDER_GUARDIAN ->
                manager.builder("FIRST_ELDER_GUARDIAN_KILL").player(killer.getUniqueId(), killer.getName()).record();
            default -> {}
        }
    }

    // ─── World Entry ──────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        String worldEnv = player.getWorld().getEnvironment().name();
        switch (worldEnv) {
            case "NETHER" ->
                manager.builder("FIRST_NETHER_ENTER").player(player.getUniqueId(), player.getName()).record();
            case "THE_END" ->
                manager.builder("FIRST_END_ENTER").player(player.getUniqueId(), player.getName()).record();
            default -> {}
        }
    }

    // ─── Inventory Close — check for full Netherite set ───────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        checkNetheriteSet(player);
    }

    private void checkNetheriteSet(Player player) {
        if (manager.hasDiscovery("FIRST_NETHERITE_ARMOR")) return;

        PlayerInventory inv = player.getInventory();
        boolean fullSet = Arrays.stream(new ItemStack[]{
                inv.getHelmet(), inv.getChestplate(),
                inv.getLeggings(), inv.getBoots()
        }).allMatch(item -> item != null && NETHERITE_ARMOR.contains(item.getType()));

        if (fullSet) {
            manager.builder("FIRST_NETHERITE_ARMOR").player(player.getUniqueId(), player.getName()).record();
        }
    }

    // ─── Beacon placement is handled via BlockPlaceEvent in case someone wants it.
    // We skip it here to keep the listener lightweight. Hooks register additional triggers.
}
