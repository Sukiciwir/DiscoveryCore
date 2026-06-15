package dev.discoverycore.halloffame;

import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

/**
 * All built-in Hall of Fame leaderboard categories.
 *
 * <p>Each category declares:
 * <ul>
 *   <li>A default display name (MiniMessage)</li>
 *   <li>An icon {@link Material}</li>
 *   <li>The soft-dependency plugin required to populate data (null = vanilla/no hook)</li>
 * </ul>
 */
public enum HofCategory {

    // ─── Economy ──────────────────────────────────────────────────────────────
    ECONOMY_BALANCE(
            "<gold><bold>Richest Player</bold></gold>",
            Material.GOLD_INGOT,
            "Vault"),

    ECONOMY_BANK(
            "<gold><bold>Highest Bank Balance</bold></gold>",
            Material.CHEST,
            "BankPlus"),
    // ─── QuickShop-Hikari 
    // ──────────────────────────────────────────────────────────────
    ECONOMY_SHOP_SALES(
            "<yellow><bold>Highest Shop Revenue</bold></yellow>",
            Material.EMERALD,
            "QuickShop-Hikari"),
    ECONOMY_TRANSACTIONS(
            "<yellow><bold>Most Transactions</bold></yellow>",
            Material.EMERALD,
            "QuickShop-Hikari"),
    // ─── Fishing ──────────────────────────────────────────────────────────────
    FISHING_TOTAL(
                "<aqua><bold>Most Fish Caught</bold></aqua>",
                Material.COD,
                "EvenMoreFish"),

    FISHING_LARGEST(
                "<aqua><bold>Largest Fish</bold></aqua>",
                Material.SALMON,
                "EvenMoreFish"),

    FISHING_RAREST(
                "<light_purple><bold>Most Rare Fish</bold></light_purple>",
                Material.PUFFERFISH,
                "EvenMoreFish"),

    // ─── Combat ───────────────────────────────────────────────────────────────
    COMBAT_KILLS(
            "<red><bold>Most Player Kills</bold></red>",
            Material.IRON_SWORD,
            null),

    COMBAT_DEATHS(
            "<gray><bold>Most Deaths</bold></gray>",
            Material.SKELETON_SKULL,
            null),

    COMBAT_BOSS_KILLS(
            "<dark_red><bold>Most Boss Kills</bold></dark_red>",
            Material.WITHER_SKELETON_SKULL,
            "Theosis"),

    // ─── Collections ──────────────────────────────────────────────────────────
    COLLECTION_DIVINE(
            "<gold><bold>Most Divine Items</bold></gold>",
            Material.NETHER_STAR,
            "RarityCore"),

    COLLECTION_ANCIENT(
            "<dark_purple><bold>Most Ancient Items</bold></dark_purple>",
            Material.ECHO_SHARD,
            "RarityCore"),

    COLLECTION_LEGACY(
            "<light_purple><bold>Most Legacy Items</bold></light_purple>",
            Material.TOTEM_OF_UNDYING,
            "RarityCore"),

    COLLECTION_COMPLETION(
            "<green><bold>Highest Collection %</bold></green>",
            Material.BOOK,
            "RarityCore"),

    // ─── Towny ────────────────────────────────────────────────────────────────
    TOWNY_TOWN_SIZE(
            "<yellow><bold>Largest Town</bold></yellow>",
            Material.OAK_DOOR,
            "Towny"),

    TOWNY_NATION_SIZE(
            "<gold><bold>Largest Nation</bold></gold>",
            Material.BEACON,
            "Towny"),

    TOWNY_RESIDENTS(
            "<green><bold>Most Residents</bold></green>",
            Material.PLAYER_HEAD,
            "Towny"),

    // ─── Playtime ─────────────────────────────────────────────────────────────
    PLAYTIME(
            "<green><bold>Highest Playtime</bold></green>",
            Material.CLOCK,
            null),

    // ─── Skills ───────────────────────────────────────────────────────────────
    SKILLS_AURA(
            "<light_purple><bold>AuraSkills Level</bold></light_purple>",
            Material.EXPERIENCE_BOTTLE,
            "AuraSkills"),

    SKILLS_JOBS(
            "<yellow><bold>Jobs Total Level</bold></yellow>",
            Material.DIAMOND_PICKAXE,
            "JobsReborn");

    // ─── Fields ───────────────────────────────────────────────────────────────

    private final String   defaultDisplayName;
    private final Material defaultIcon;

    /** Soft-dependency plugin name required; {@code null} = no dependency needed. */
    @Nullable
    private final String requiredPlugin;

    HofCategory(String defaultDisplayName, Material defaultIcon, @Nullable String requiredPlugin) {
        this.defaultDisplayName = defaultDisplayName;
        this.defaultIcon        = defaultIcon;
        this.requiredPlugin     = requiredPlugin;
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    public String   getDefaultDisplayName() { return defaultDisplayName; }
    public Material getDefaultIcon()        { return defaultIcon; }

    @Nullable
    public String getRequiredPlugin() { return requiredPlugin; }

    public boolean requiresPlugin() { return requiredPlugin != null && !requiredPlugin.isEmpty(); }

    // ─── Util ─────────────────────────────────────────────────────────────────

    @Nullable
    public static HofCategory fromString(String name) {
        if (name == null) return null;
        for (HofCategory cat : values()) {
            if (cat.name().equalsIgnoreCase(name)) return cat;
        }
        return null;
    }
}
