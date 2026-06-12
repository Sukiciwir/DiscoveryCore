package dev.discoverycore.discovery;

/**
 * Top-level categories for Discovery events.
 * Each category groups related discovery types together in the GUI.
 */
public enum DiscoveryCategory {

    ITEMS("Items", "<blue>Items</blue>", "COMPASS"),
    ECONOMY("Economy", "<gold>Economy</gold>", "GOLD_INGOT"),
    FISHING("Fishing", "<aqua>Fishing</aqua>", "FISHING_ROD"),
    COMBAT("Combat", "<red>Combat</red>", "IRON_SWORD"),
    BOSSES("Bosses", "<dark_red>Bosses</dark_red>", "WITHER_SKELETON_SKULL"),
    COLLECTIONS("Collections", "<green>Collections</green>", "BOOK"),
    TOWNS("Towns", "<yellow>Towns</yellow>", "OAK_DOOR"),
    NATIONS("Nations", "<gold>Nations</gold>", "BEACON"),
    PLAYTIME("Playtime", "<green>Playtime</green>", "CLOCK"),
    SKILLS("Skills", "<light_purple>Skills</light_purple>", "EXPERIENCE_BOTTLE"),
    CUSTOM("Custom", "<gray>Custom</gray>", "PAPER");

    private final String displayName;
    private final String miniMessage;
    private final String iconMaterial;

    DiscoveryCategory(String displayName, String miniMessage, String iconMaterial) {
        this.displayName  = displayName;
        this.miniMessage  = miniMessage;
        this.iconMaterial = iconMaterial;
    }

    public String getDisplayName()  { return displayName; }
    public String getMiniMessage()  { return miniMessage; }
    public String getIconMaterial() { return iconMaterial; }

    public static DiscoveryCategory fromString(String name) {
        if (name == null) return CUSTOM;
        for (DiscoveryCategory cat : values()) {
            if (cat.name().equalsIgnoreCase(name)) return cat;
        }
        return CUSTOM;
    }
}
