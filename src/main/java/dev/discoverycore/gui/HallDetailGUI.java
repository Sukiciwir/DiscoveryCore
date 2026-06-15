package dev.discoverycore.gui;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.MuseumHall;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays the top entries for a specific Museum Hall.
 */
public final class HallDetailGUI extends GuiBase {

    private final MainConfig config;
    private final MessageConfig messages;

    public HallDetailGUI(
            @NotNull MainConfig config,
            @NotNull MessageConfig messages) {
        this.config = config;
        this.messages = messages;
    }

    public void open(@NotNull Player player, @NotNull MuseumHall hall) {
        createInventory(54, "<white>" + hall.getDisplayName() + " - Top 30</white>");
        fill(hall);
        player.openInventory(inventory);
    }

    private void fill(MuseumHall hall) {
        fillBorder(config.getBorderMaterial());

        List<HallEntry> entries = hall.getTopEntries();
        int slot = 10;
        int rank = 1;

        for (HallEntry entry : entries) {
            // Skip border slots
            while (slot % 9 == 0 || slot % 9 == 8 || slot >= 44) {
                slot++;
                if (slot > 53) break;
            }
            if (slot > 44) break;

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Rank: <yellow>#" + rank + "</yellow></gray>");
            lore.add("<gray>Score: <aqua>" + entry.formattedValue() + "</aqua></gray>");
            lore.add("<gray>Source: <green>" + entry.description() + "</green></gray>");

            inventory.setItem(slot, buildSkull(
                    entry.playerUuid(),
                    "<yellow>" + entry.playerName() + "</yellow>",
                    lore
            ));

            slot++;
            rank++;
        }
    }

    public void handleClick(int slot, Player player) {
        // Just display, no clicks needed except maybe a back button
        // A back button could go in slot 49 but since we don't store 
        // the previous GUI state easily here, they can just use /discovery.
    }
}
