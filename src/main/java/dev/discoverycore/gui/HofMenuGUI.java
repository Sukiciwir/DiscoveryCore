package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.halloffame.HofManager;
import dev.discoverycore.halloffame.MuseumHall;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lists all active Museum Halls.
 * Clicking a Hall opens the HallDetailGUI.
 */
public final class HofMenuGUI extends GuiBase {

    private final MainConfig config;
    private final MessageConfig messages;
    private final HofManager hofManager;
    private final HallDetailGUI hallDetailGUI;

    // Slot mappings
    private final List<String> hallKeys = new ArrayList<>();

    public HofMenuGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages,
            @NotNull HofManager hofManager) {
        this.config = config;
        this.messages = messages;
        this.hofManager = hofManager;
        this.hallDetailGUI = new HallDetailGUI(config, messages);
    }

    public void open(@NotNull Player player) {
        // Standard 54 slot GUI
        createInventory(54, "Museum Halls");
        fill();
        player.openInventory(inventory);
    }

    private void fill() {
        fillBorder(config.getBorderMaterial());

        hallKeys.clear();
        int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
        int i = 0;

        for (MuseumHall hall : hofManager.getAllHalls()) {
            if (i >= slots.length) break;
            
            hallKeys.add(hall.getHallId());
            
            Material icon = switch (hall.getHallId()) {
                case "DISCOVERY_HALL" -> Material.COMPASS;
                case "COMBAT_HALL"    -> Material.NETHERITE_SWORD;
                case "WEALTH_HALL"    -> Material.GOLD_INGOT;
                case "MERCHANT_HALL"  -> Material.EMERALD;
                case "SKILLS_HALL"    -> Material.ENCHANTED_BOOK;
                case "FISHING_HALL"   -> Material.FISHING_ROD;
                case "TOWN_HALL"      -> Material.BEACON;
                case "RELIC_HALL"     -> Material.DRAGON_EGG;
                default -> Material.BOOK;
            };

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Click to view the top</gray>");
            lore.add("<gray>entries in this hall.</gray>");

            inventory.setItem(slots[i], buildItem(icon, "<aqua>" + hall.getDisplayName() + "</aqua>", lore));
            i++;
        }
    }

    public void handleClick(int slot, Player player) {
        int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
        int index = -1;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) {
                index = i;
                break;
            }
        }

        if (index >= 0 && index < hallKeys.size()) {
            String hallKey = hallKeys.get(index);
            MuseumHall hall = hofManager.getHall(hallKey);
            if (hall != null) {
                hallDetailGUI.open(player, hall);
            }
        }
    }
    
    public HallDetailGUI getHallDetailGUI() {
        return hallDetailGUI;
    }
}
