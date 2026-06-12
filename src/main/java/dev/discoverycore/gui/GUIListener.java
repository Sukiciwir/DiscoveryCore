package dev.discoverycore.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Single listener that routes all inventory interactions for DiscoveryCore GUIs.
 *
 * <p>Identifies our GUIs via their {@link InventoryHolder} type
 * ({@link GuiBase} subclasses), so no fragile title-matching is needed.
 */
public final class GUIListener implements Listener {

    private final MainMenuGUI mainMenuGUI;

    public GUIListener(@NotNull MainMenuGUI mainMenuGUI) {
        this.mainMenuGUI = mainMenuGUI;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();

        // Only handle our GUIs
        if (!(holder instanceof GuiBase)) return;
        event.setCancelled(true);

        // Ignore clicks outside the top inventory
        if (event.getClickedInventory() == null) return;
        if (!event.getClickedInventory().equals(top)) return;

        int slot = event.getSlot();
        route(holder, slot, player);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof GuiBase) {
            event.setCancelled(true);
        }
    }

    // ─── Routing ──────────────────────────────────────────────────────────────

    private void route(@NotNull InventoryHolder holder, int slot, @NotNull Player player) {
        if (holder instanceof MainMenuGUI gui) {
            gui.handleClick(slot, player);
            return;
        }
        if (holder instanceof DiscoveryListGUI gui) {
            gui.handleClick(slot, player, mainMenuGUI);
            return;
        }
        if (holder instanceof HofMenuGUI gui) {
            gui.handleClick(slot, player, mainMenuGUI);
            return;
        }
        if (holder instanceof HofLeaderboardGUI gui) {
            gui.handleClick(slot, player);
            return;
        }
        if (holder instanceof StatisticsGUI gui) {
            gui.handleClick(slot, player, mainMenuGUI);
        }
    }
}
