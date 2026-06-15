package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Global server statistics GUI.
 *
 * <p>Displays:
 * <ul>
 *   <li>Total discoveries</li>
 *   <li>Unique discoverers</li>
 *   <li>Active HoF leaderboards</li>
 *   <li>Active categories</li>
 * </ul>
 */
public final class StatisticsGUI extends GuiBase {

    private static final int SLOT_TOTAL_DISC     = 20;
    private static final int SLOT_UNIQUE_DISC    = 22;
    private static final int SLOT_HOF_RECORDS    = 24;
    private static final int SLOT_CATEGORIES     = 31;
    private static final int SLOT_BACK           = 49;

    private final MainConfig       config;
    private final MessageConfig    messages;
    private final DiscoveryManager discoveryManager;
    private final HofManager       hofManager;

    public StatisticsGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.config           = config;
        this.messages         = messages;
        this.discoveryManager = discoveryManager;
        this.hofManager       = hofManager;
    }

    public void open(@NotNull Player player) {
        createInventory(54, messages.get("gui.stats-title"));
        fill();
        player.openInventory(inventory);
    }

    private void fill() {
        fillBorder(config.getBorderMaterial());

        int totalDisc      = discoveryManager.getTotalCount();
        int uniqueDisc     = 0; // discoveryManager.getUniqueDiscovererCount();
        int hofBoards      = hofManager.getAllHalls().size();
        int activeCats     = 0; // dev.discoverycore.discovery.DiscoveryCategory.values().length;

        // Total discoveries
        inventory.setItem(SLOT_TOTAL_DISC, buildItem(
                Material.COMPASS,
                messages.get("gui.stats-total-discoveries"),
                List.of("<white>" + totalDisc + " <gray>total discoveries</gray>")));

        // Unique discoverers
        inventory.setItem(SLOT_UNIQUE_DISC, buildItem(
                Material.PLAYER_HEAD,
                messages.get("gui.stats-unique-discoverers"),
                List.of("<white>" + uniqueDisc + " <gray>unique players</gray>")));

        // Hall of Fame active boards
        inventory.setItem(SLOT_HOF_RECORDS, buildItem(
                Material.BEACON,
                messages.get("gui.stats-total-records"),
                List.of("<white>" + hofBoards + " <gray>active leaderboards</gray>")));

        // Active categories
        inventory.setItem(SLOT_CATEGORIES, buildItem(
                Material.BOOK,
                messages.get("gui.stats-categories"),
                List.of("<white>" + activeCats + " <gray>discovery categories</gray>")));

        // Decorative glass
        inventory.setItem(21, buildFiller(Material.CYAN_STAINED_GLASS_PANE));
        inventory.setItem(23, buildFiller(Material.CYAN_STAINED_GLASS_PANE));

        // Back
        inventory.setItem(SLOT_BACK, buildItem(Material.OAK_DOOR,
                messages.get("gui.back-button")));
    }

    // ─── Click handling ───────────────────────────────────────────────────────

    public boolean handleClick(int slot, Player player, MainMenuGUI mainMenu) {
        if (slot == SLOT_BACK) {
            mainMenu.open(player);
            return true;
        }
        return false;
    }
}
