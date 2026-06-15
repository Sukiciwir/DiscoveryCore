package dev.discoverycore.discovery;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Top-level categories for Discovery events.
 * Extensible registry to allow custom categories.
 */
public final class DiscoveryCategory {

    private static final Map<String, DiscoveryCategory> REGISTRY = new ConcurrentHashMap<>();

    public static final DiscoveryCategory ITEM = register("ITEM", "Item", "<blue>Item</blue>", "COMPASS");
    public static final DiscoveryCategory RARITY = register("RARITY", "Rarity", "<light_purple>Rarity</light_purple>", "NETHER_STAR");
    public static final DiscoveryCategory EXPEDITION = register("EXPEDITION", "Expedition", "<aqua>Expedition</aqua>", "SPYGLASS");
    public static final DiscoveryCategory EVENT = register("EVENT", "Event", "<gold>Event</gold>", "BEACON");
    public static final DiscoveryCategory SEASONAL = register("SEASONAL", "Seasonal", "<green>Seasonal</green>", "SNOWBALL");
    public static final DiscoveryCategory MARKET = register("MARKET", "Market", "<yellow>Market</yellow>", "GOLD_INGOT");
    public static final DiscoveryCategory ACHIEVEMENT = register("ACHIEVEMENT", "Achievement", "<red>Achievement</red>", "TOTEM_OF_UNDYING");
    public static final DiscoveryCategory TITLE = register("TITLE", "Title", "<dark_purple>Title</dark_purple>", "NAME_TAG");
    public static final DiscoveryCategory CUSTOM = register("CUSTOM", "Custom", "<gray>Custom</gray>", "PAPER");
    public static final DiscoveryCategory ITEM_STORY = register("ITEM_STORY", "Item Story", "<gold>Item Story</gold>", "WRITTEN_BOOK");

    private final String id;
    private final String displayName;
    private final String miniMessage;
    private final String iconMaterial;

    private DiscoveryCategory(String id, String displayName, String miniMessage, String iconMaterial) {
        this.id = id;
        this.displayName = displayName;
        this.miniMessage = miniMessage;
        this.iconMaterial = iconMaterial;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getMiniMessage() { return miniMessage; }
    public String getIconMaterial() { return iconMaterial; }

    @NotNull
    public static DiscoveryCategory register(@NotNull String id, @NotNull String displayName, @NotNull String miniMessage, @NotNull String iconMaterial) {
        DiscoveryCategory category = new DiscoveryCategory(id.toUpperCase(), displayName, miniMessage, iconMaterial);
        REGISTRY.put(category.getId(), category);
        return category;
    }

    @NotNull
    public static DiscoveryCategory fromString(String name) {
        if (name == null) return CUSTOM;
        return REGISTRY.getOrDefault(name.toUpperCase(), CUSTOM);
    }

    @NotNull
    public static Collection<DiscoveryCategory> values() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DiscoveryCategory that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
