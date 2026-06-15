package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Paginated list of all server discoveries, newest first.
 *
 * <p>Layout (54-slot):
 * <pre>
 * slots 0-44:  discovery items (up to 45 per page)
 * slot 45:     ← Prev   (Material.ARROW)
 * slots 46-52: filler
 * slot 53:     Next →   (Material.ARROW)
 * slot 49:     page info (paper)
 * slot 47:     back button
 * </pre>
 */
public final class DiscoveryListGUI extends GuiBase {

    private static final int PAGE_SIZE   = 45;
    private static final int SLOT_PREV   = 45;
    private static final int SLOT_BACK   = 47;
    private static final int SLOT_INFO   = 49;
    private static final int SLOT_NEXT   = 53;

    private final MainConfig       config;
    private final MessageConfig    messages;
    private final DiscoveryManager discoveryManager;

    /** State per open: stored here because GUI is shared, opened fresh each time. */
    private int currentPage;
    private List<DiscoveryEntry> allEntries;

    public DiscoveryListGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull DiscoveryManager discoveryManager) {
        this.config           = config;
        this.messages         = messages;
        this.discoveryManager = discoveryManager;
    }

    public void open(@NotNull Player player, int page) {
        this.allEntries  = discoveryManager.getAllDiscoveries();
        this.currentPage = clampPage(page);
        createInventory(54, messages.get("gui.discovery-list-title"));
        fill();
        player.openInventory(inventory);
    }

    private void fill() {
        inventory.clear();
        int totalPages = totalPages();
        int start = currentPage * PAGE_SIZE;

        // ── Fill discovery entries ─────────────────────────────────────────
        for (int i = 0; i < PAGE_SIZE; i++) {
            int idx = start + i;
            if (idx >= allEntries.size()) break;
            inventory.setItem(i, buildEntry(allEntries.get(idx)));
        }

        // ── Navigation row ────────────────────────────────────────────────
        // Bottom row filler
        ItemStack filler = buildFiller(config.getBorderMaterial());
        for (int s = 45; s < 54; s++) inventory.setItem(s, filler);

        if (currentPage > 0) {
            inventory.setItem(SLOT_PREV, buildItem(Material.ARROW,
                    messages.get("gui.page-prev")));
        }
        if (currentPage < totalPages - 1) {
            inventory.setItem(SLOT_NEXT, buildItem(Material.ARROW,
                    messages.get("gui.page-next")));
        }

        inventory.setItem(SLOT_INFO, buildItem(Material.PAPER,
                messages.get("gui.page-info",
                        "page",  String.valueOf(currentPage + 1),
                        "total", String.valueOf(Math.max(1, totalPages)))));

        inventory.setItem(SLOT_BACK, buildItem(Material.OAK_DOOR,
                messages.get("gui.back-button")));
    }

    private ItemStack buildEntry(@NotNull DiscoveryEntry entry) {
        Material icon = Material.matchMaterial(entry.getCategory().getIconMaterial());
        if (icon == null) icon = Material.PAPER;

        List<String> loreTemplate = messages.getList("gui.discovery-entry-lore");
        List<String> lore = loreTemplate.stream().map(line -> line
                .replace("{category}", entry.getCategory().getDisplayName())
                .replace("{type}",     entry.getDiscoveryType())
                .replace("{player}",   entry.getPlayerName())
                .replace("{date}",     entry.getFormattedDate()))
                .toList();

        String title = entry.getDiscoveryObject();
        if (title == null || title.equalsIgnoreCase("Unknown")) {
            title = entry.getDiscoveryType();
        }

        return buildItem(icon,
                messages.get("gui.discovery-entry-name", "object", title),
                lore);
    }

    // ─── Click handling ───────────────────────────────────────────────────────

    public boolean handleClick(int slot, Player player, MainMenuGUI mainMenu) {
        if (slot == SLOT_PREV && currentPage > 0) {
            open(player, currentPage - 1);
            return true;
        }
        if (slot == SLOT_NEXT && currentPage < totalPages() - 1) {
            open(player, currentPage + 1);
            return true;
        }
        if (slot == SLOT_BACK) {
            mainMenu.open(player);
            return true;
        }
        return false;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private int totalPages() {
        return Math.max(1, (int) Math.ceil((double) allEntries.size() / PAGE_SIZE));
    }

    private int clampPage(int page) {
        return Math.max(0, Math.min(page, totalPages() - 1));
    }

    public int getCurrentPage() { return currentPage; }
}
