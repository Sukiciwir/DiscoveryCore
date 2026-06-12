package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofLeaderboard;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the top-N entries for a specific Hall of Fame category.
 *
 * <p>Layout (54-slot):
 * <pre>
 * G G G G G G G G G  row 0 (border)
 * G [1][2][3][4][5]G  row 1 — entries 1-7
 * G [6][7]...     G  row 2 — entries 8-10
 * G               G  row 3
 * G               G  row 4
 * G G G ← G G G G G  row 5 (border + back)
 * </pre>
 * Entries are placed left-to-right, top-to-bottom in the inner area.
 */
public final class HofLeaderboardGUI extends GuiBase {

    private static final int SLOT_BACK = 49;

    // Inner slots: rows 1-3, cols 1-7 (21 inner slots)
    private static final int[] ENTRY_SLOTS = buildEntrySlots();

    private final MainConfig    config;
    private final MessageConfig messages;
    private final HofManager    hofManager;

    // Current state
    private @Nullable HofCategory currentCategory;
    private @Nullable HofMenuGUI  parentMenu;

    public HofLeaderboardGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull HofManager hofManager) {
        this.config     = config;
        this.messages   = messages;
        this.hofManager = hofManager;
    }

    public void open(@NotNull Player player, @NotNull HofCategory category, @NotNull HofMenuGUI parent) {
        this.currentCategory = category;
        this.parentMenu      = parent;

        MainConfig.HofCategoryConfig catCfg = config.getHofCategoryConfig(category);
        createInventory(54, messages.get("gui.hof-leaderboard-title", "category",
                MM.stripTags(catCfg.displayName())));
        fill(category, catCfg);
        player.openInventory(inventory);
    }

    private void fill(@NotNull HofCategory category, @NotNull MainConfig.HofCategoryConfig catCfg) {
        fillBorder(config.getBorderMaterial());

        HofLeaderboard board = hofManager.getLeaderboard(category);
        List<HofEntry> entries = (board != null) ? board.getEntries() : List.of();

        for (int i = 0; i < ENTRY_SLOTS.length; i++) {
            if (i >= entries.size()) break;
            HofEntry entry = entries.get(i);
            inventory.setItem(ENTRY_SLOTS[i], buildEntryItem(entry));
        }

        if (entries.isEmpty()) {
            inventory.setItem(22, buildItem(Material.BARRIER,
                    messages.get("gui.hof-empty")));
        }

        // Back button
        inventory.setItem(SLOT_BACK, buildItem(Material.OAK_DOOR,
                messages.get("gui.hof-back-button")));
    }

    private ItemStack buildEntryItem(@NotNull HofEntry entry) {
        ItemStack item;

        if (config.isShowSkulls()) {
            item = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta skull = (SkullMeta) item.getItemMeta();
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getPlayerUuid());
            skull.setOwningPlayer(op);

            // Apply name + lore via skull meta
            skull.displayName(mm(messages.get("gui.hof-entry-name",
                    "rank", String.valueOf(entry.getRank()),
                    "player", entry.getPlayerName())));

            List<String> lore = new ArrayList<>();
            for (String line : messages.getList("gui.hof-entry-lore")) {
                lore.add(line
                        .replace("{value}",   entry.getFormattedValue())
                        .replace("{updated}", entry.getFormattedLastUpdated()));
            }
            skull.lore(lore.stream().map(this::mm).toList());
            skull.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(skull);
        } else {
            item = buildItem(
                    Material.PAPER,
                    messages.get("gui.hof-entry-name",
                            "rank", String.valueOf(entry.getRank()),
                            "player", entry.getPlayerName()),
                    messages.getList("gui.hof-entry-lore").stream().map(line -> line
                            .replace("{value}", entry.getFormattedValue())
                            .replace("{updated}", entry.getFormattedLastUpdated())).toList());
        }

        // Add rank-based color to the head's name slot
        return item;
    }

    // ─── Click handling ───────────────────────────────────────────────────────

    public boolean handleClick(int slot, Player player) {
        if (slot == SLOT_BACK && parentMenu != null) {
            parentMenu.open(player);
            return true;
        }
        return false;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private static int[] buildEntrySlots() {
        List<Integer> s = new ArrayList<>();
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 7; col++) {
                s.add(row * 9 + col);
            }
        }
        return s.stream().mapToInt(Integer::intValue).toArray();
    }
}
