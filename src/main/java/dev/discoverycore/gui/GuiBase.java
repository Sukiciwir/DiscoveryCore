package dev.discoverycore.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for all DiscoveryCore inventory GUIs.
 *
 * <p>Implements {@link InventoryHolder} so click events can reliably identify
 * which GUI produced the inventory (no title-matching needed).
 */
public abstract class GuiBase implements InventoryHolder {

    protected static final MiniMessage MM = MiniMessage.miniMessage();

    protected Inventory inventory;

    // ─── Factory ──────────────────────────────────────────────────────────────

    protected Inventory createInventory(int size, @NotNull String titleMiniMessage) {
        Component title = MM.deserialize(titleMiniMessage);
        inventory = Bukkit.createInventory(this, size, title);
        return inventory;
    }

    // ─── InventoryHolder ──────────────────────────────────────────────────────

    @Override
    @NotNull
    public Inventory getInventory() {
        return inventory;
    }

    // ─── Item Builders ────────────────────────────────────────────────────────

    /**
     * Build a display-only item with a MiniMessage name and lore lines.
     */
    protected ItemStack buildItem(
            @NotNull Material material,
            @NotNull String nameMM,
            @NotNull List<String> loreMM) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(MM.deserialize(nameMM));
        meta.lore(loreMM.stream().map(MM::deserialize).toList());
        // Hide all attribute flags for clean display items
        meta.addItemFlags(
                org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES,
                org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS,
                org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE
        );
        item.setItemMeta(meta);
        return item;
    }

    /** Convenience: single-line name, no lore. */
    protected ItemStack buildItem(@NotNull Material material, @NotNull String nameMM) {
        return buildItem(material, nameMM, List.of());
    }

    /**
     * Build a player skull item.
     */
    protected ItemStack buildSkull(
            @NotNull java.util.UUID ownerUuid,
            @NotNull String nameMM,
            @NotNull List<String> loreMM) {

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) item.getItemMeta();
        meta.displayName(MM.deserialize(nameMM));
        meta.lore(loreMM.stream().map(MM::deserialize).toList());
        OfflinePlayer owner = Bukkit.getOfflinePlayer(ownerUuid);
        meta.setOwningPlayer(owner);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Build a border/filler pane with no name.
     */
    protected ItemStack buildFiller(@NotNull Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.empty());
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Fill a full row (9 slots) starting at {@code rowStart} with a filler item.
     */
    protected void fillRow(int rowStart, @NotNull ItemStack filler) {
        for (int i = rowStart; i < rowStart + 9; i++) {
            inventory.setItem(i, filler);
        }
    }

    /**
     * Fill border (top row + bottom row + left/right columns) of a 54-slot inventory.
     */
    protected void fillBorder(@NotNull Material borderMaterial) {
        ItemStack filler = buildFiller(borderMaterial);
        // Top row (0-8) and bottom row (45-53)
        for (int i = 0; i < 9; i++) inventory.setItem(i, filler);
        for (int i = 45; i < 54; i++) inventory.setItem(i, filler);
        // Left column: 9,18,27,36 — right column: 17,26,35,44
        for (int row = 1; row <= 4; row++) {
            inventory.setItem(row * 9, filler);
            inventory.setItem(row * 9 + 8, filler);
        }
    }

    /**
     * Parse MiniMessage. Shortcut for sub-classes.
     */
    protected Component mm(@NotNull String miniMessage) {
        return MM.deserialize(miniMessage);
    }
}
