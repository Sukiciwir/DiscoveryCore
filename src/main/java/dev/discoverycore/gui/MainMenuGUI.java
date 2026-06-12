package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Main hub GUI opened by {@code /discovery}.
 *
 * <p>Layout (54-slot):
 * <pre>
 * G G G G G G G G G   row 0  (border)
 * G . . . . . . . G   row 1
 * G . D . . . H . G   row 2  D=Discoveries(20) H=HallOfFame(24)
 * G . . . S . . . G   row 3  S=Statistics(31)
 * G . . . . . . . G   row 4
 * G G G G G G G G G   row 5  (border)
 * </pre>
 */
public final class MainMenuGUI extends GuiBase {

    // Slot indices for main buttons
    private static final int SLOT_DISCOVERIES = 20;
    private static final int SLOT_HOF         = 24;
    private static final int SLOT_STATISTICS  = 31;

    private final MainConfig       config;
    private final MessageConfig    messages;
    private final DiscoveryManager discoveryManager;
    private final HofManager       hofManager;

    // Sub-GUIs (lazy-created per open call)
    private final DiscoveryListGUI  discoveryListGUI;
    private final HofMenuGUI        hofMenuGUI;
    private final StatisticsGUI     statisticsGUI;

    public MainMenuGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.config           = config;
        this.messages         = messages;
        this.discoveryManager = discoveryManager;
        this.hofManager       = hofManager;
        this.discoveryListGUI = new DiscoveryListGUI(config, messages, discoveryManager);
        this.hofMenuGUI       = new HofMenuGUI(config, messages, hofManager);
        this.statisticsGUI    = new StatisticsGUI(config, messages, discoveryManager, hofManager);
    }

    /** Open a fresh main menu for the given player. */
    public void open(@NotNull Player player) {
        createInventory(54, messages.get("gui.main-title"));
        fill();
        player.openInventory(inventory);
    }

    private void fill() {
        fillBorder(config.getBorderMaterial());

        // ── Discoveries button ─────────────────────────────────────────────
        inventory.setItem(SLOT_DISCOVERIES, buildItem(
                Material.COMPASS,
                messages.get("gui.discoveries-button-name"),
                messages.getList("gui.discoveries-button-lore")));

        // ── Hall of Fame button ────────────────────────────────────────────
        inventory.setItem(SLOT_HOF, buildItem(
                Material.BEACON,
                messages.get("gui.hof-button-name"),
                messages.getList("gui.hof-button-lore")));

        // ── Statistics button ──────────────────────────────────────────────
        inventory.setItem(SLOT_STATISTICS, buildItem(
                Material.BOOK,
                messages.get("gui.stats-button-name"),
                messages.getList("gui.stats-button-lore")));

        // ── Decorative accent items ────────────────────────────────────────
        inventory.setItem(21, buildFiller(Material.LIGHT_BLUE_STAINED_GLASS_PANE));
        inventory.setItem(23, buildFiller(Material.LIGHT_BLUE_STAINED_GLASS_PANE));
        inventory.setItem(29, buildFiller(Material.YELLOW_STAINED_GLASS_PANE));
        inventory.setItem(33, buildFiller(Material.YELLOW_STAINED_GLASS_PANE));
    }

    // ─── Click delegation ─────────────────────────────────────────────────────

    public void handleClick(int slot, Player player) {
        switch (slot) {
            case SLOT_DISCOVERIES -> discoveryListGUI.open(player, 0);
            case SLOT_HOF         -> hofMenuGUI.open(player);
            case SLOT_STATISTICS  -> statisticsGUI.open(player);
        }
    }

    // ─── Expose sub-GUIs for click routing ────────────────────────────────────
    public DiscoveryListGUI  getDiscoveryListGUI() { return discoveryListGUI; }
    public HofMenuGUI        getHofMenuGUI()       { return hofMenuGUI; }
    public StatisticsGUI     getStatisticsGUI()    { return statisticsGUI; }
}
