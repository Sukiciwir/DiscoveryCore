package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofLeaderboard;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Hall of Fame category picker GUI.
 *
 * <p>Shows all built-in HoF categories in a 54-slot chest.
 * Greyed out if the required plugin is not available.
 */
public final class HofMenuGUI extends GuiBase {

    private static final int SLOT_BACK = 49;

    private final MainConfig    config;
    private final MessageConfig messages;
    private final HofManager    hofManager;

    private final HofLeaderboardGUI leaderboardGUI;

    public HofMenuGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull HofManager hofManager) {
        this.config         = config;
        this.messages       = messages;
        this.hofManager     = hofManager;
        this.leaderboardGUI = new HofLeaderboardGUI(config, messages, hofManager);
    }

    public void open(@NotNull Player player) {
        createInventory(54, messages.get("gui.hof-menu-title"));
        fill();
        player.openInventory(inventory);
    }

    private void fill() {
        fillBorder(config.getBorderMaterial());

        // Place category buttons in slots 10-43 (inner 4 rows × 7 cols)
        HofCategory[] cats = HofCategory.values();
        int[] slots = innerSlots();
        int slotIdx = 0;

        for (HofCategory cat : cats) {
            if (slotIdx >= slots.length) break;
            MainConfig.HofCategoryConfig catCfg = config.getHofCategoryConfig(cat);
            if (!catCfg.enabled()) continue;

            HofLeaderboard board = hofManager.getLeaderboard(cat);
            boolean available = board != null && board.hasProvider();

            inventory.setItem(slots[slotIdx++], buildCategoryButton(cat, catCfg, board, available));
        }

        // Back button
        inventory.setItem(SLOT_BACK, buildItem(Material.OAK_DOOR,
                messages.get("gui.back-button")));
    }

    private ItemStack buildCategoryButton(
            @NotNull HofCategory cat,
            @NotNull MainConfig.HofCategoryConfig catCfg,
            @Nullable HofLeaderboard board,
            boolean available) {

        Material icon = available ? catCfg.icon() : Material.BARRIER;
        List<String> lore = new ArrayList<>();

        if (available && board != null) {
            HofEntry top = board.getTop();
            String topPlayer = top != null ? top.getPlayerName() : "<gray>—";
            String topValue  = top != null ? top.getFormattedValue() : "—";

            for (String line : messages.getList("gui.hof-category-lore")) {
                lore.add(line.replace("{top_player}", topPlayer)
                             .replace("{top_value}", topValue));
            }
        } else {
            String req = catCfg.requiredHook().isEmpty() ? cat.getRequiredPlugin() : catCfg.requiredHook();
            for (String line : messages.getList("gui.hof-unavailable-lore")) {
                lore.add(line.replace("{hook}", req != null ? req : "Unknown"));
            }
        }

        return buildItem(icon, catCfg.displayName(), lore);
    }

    // ─── Click handling ───────────────────────────────────────────────────────

    public boolean handleClick(int slot, Player player, MainMenuGUI mainMenu) {
        if (slot == SLOT_BACK) {
            mainMenu.open(player);
            return true;
        }

        // Map slot back to a category
        int[] slots = innerSlots();
        HofCategory[] cats = HofCategory.values();
        int slotIdx = 0;

        for (HofCategory cat : cats) {
            MainConfig.HofCategoryConfig catCfg = config.getHofCategoryConfig(cat);
            if (!catCfg.enabled()) continue;
            if (slotIdx < slots.length && slots[slotIdx] == slot) {
                HofLeaderboard board = hofManager.getLeaderboard(cat);
                if (board != null && board.hasProvider()) {
                    leaderboardGUI.open(player, cat, this);
                    return true;
                }
            }
            slotIdx++;
        }
        return false;
    }

    /** 28 inner slots (rows 1-4, cols 1-7, skipping borders). */
    private int[] innerSlots() {
        List<Integer> s = new ArrayList<>();
        for (int row = 1; row <= 4; row++) {
            for (int col = 1; col <= 7; col++) {
                s.add(row * 9 + col);
            }
        }
        return s.stream().mapToInt(Integer::intValue).toArray();
    }

    public HofLeaderboardGUI getLeaderboardGUI() { return leaderboardGUI; }
}
