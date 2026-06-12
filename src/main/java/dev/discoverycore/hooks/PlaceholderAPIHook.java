package dev.discoverycore.hooks;

import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofLeaderboard;
import dev.discoverycore.halloffame.HofManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI expansion for DiscoveryCore.
 *
 * <h3>Discovery placeholders ({@code %discovery_…%})</h3>
 * <pre>
 * %discovery_total%                       Total discovery count
 * %discovery_unique_players%              Number of unique discoverers
 * %discovery_holder_<TYPE_KEY>%           Player name who holds a discovery
 * %discovery_date_<TYPE_KEY>%             Date of a discovery
 * %discovery_has_<TYPE_KEY>%              "true"/"false" — whether discovery exists
 * </pre>
 *
 * <h3>Hall of Fame placeholders ({@code %hof_…%})</h3>
 * <pre>
 * %hof_<CATEGORY>_player%                 #1 player name
 * %hof_<CATEGORY>_value%                  #1 value (formatted)
 * %hof_<CATEGORY>_rank_<N>_player%        Nth player name
 * %hof_<CATEGORY>_rank_<N>_value%         Nth value
 * %hof_total_leaderboards%               Number of active leaderboards
 * </pre>
 *
 * <p>All category names are case-insensitive.
 */
public final class PlaceholderAPIHook extends PlaceholderExpansion {

    private final JavaPlugin       plugin;
    private final DiscoveryManager discoveryManager;
    private final HofManager       hofManager;

    public PlaceholderAPIHook(
            @NotNull JavaPlugin plugin,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.plugin           = plugin;
        this.discoveryManager = discoveryManager;
        this.hofManager       = hofManager;
    }

    @Override @NotNull public String getIdentifier() { return "discovery"; }
    @Override @NotNull public String getAuthor()     { return "DiscoveryCore"; }
    @Override @NotNull public String getVersion()    { return plugin.getDescription().getVersion(); }
    @Override public boolean persist()               { return true; }
    @Override public boolean canRegister()           { return true; }

    @Override
    public boolean register() {
        return super.register(); }
    public void unload()   { unregister(); }

    // ─── Placeholder resolution ────────────────────────────────────────────────

    @Override
    @Nullable
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        String lower = params.toLowerCase();

        // ── Discovery placeholders ─────────────────────────────────────────
        if (lower.equals("total")) {
            return String.valueOf(discoveryManager.getTotalCount());
        }
        if (lower.equals("unique_players")) {
            return String.valueOf(discoveryManager.getUniqueDiscovererCount());
        }
        if (lower.startsWith("holder_")) {
            String typeKey = params.substring("holder_".length()).toUpperCase();
            DiscoveryEntry entry = discoveryManager.getDiscovery(typeKey);
            return entry != null ? entry.getPlayerName() : "";
        }
        if (lower.startsWith("date_")) {
            String typeKey = params.substring("date_".length()).toUpperCase();
            DiscoveryEntry entry = discoveryManager.getDiscovery(typeKey);
            return entry != null ? entry.getFormattedDate() : "";
        }
        if (lower.startsWith("has_")) {
            String typeKey = params.substring("has_".length()).toUpperCase();
            return discoveryManager.hasDiscovery(typeKey) ? "true" : "false";
        }

        // ── HoF placeholders ──────────────────────────────────────────────
        if (lower.equals("hof_total_leaderboards")) {
            return String.valueOf(hofManager.getActiveLeaderboardCount());
        }

        if (lower.startsWith("hof_")) {
            String rest = lower.substring("hof_".length()); // e.g. "economy_balance_player"
            return resolveHof(rest);
        }

        return null; // unknown placeholder
    }

    private @Nullable String resolveHof(@NotNull String rest) {
        // Format: <category>_player | <category>_value
        //       | <category>_rank_<N>_player | <category>_rank_<N>_value

        // Try rank-specific format first: ends with _rank_<N>_player or _rank_<N>_value
        if (rest.contains("_rank_")) {
            int rankIdx = rest.lastIndexOf("_rank_");
            String catId  = rest.substring(0, rankIdx).toUpperCase();
            String suffix = rest.substring(rankIdx + "_rank_".length()); // "3_player"
            String[] parts = suffix.split("_", 2);
            if (parts.length == 2) {
                try {
                    int n = Integer.parseInt(parts[0]);
                    HofLeaderboard board = hofManager.getLeaderboard(catId);
                    if (board == null) return "";
                    HofEntry entry = board.getEntry(n);
                    if (entry == null) return "";
                    return parts[1].equals("player") ? entry.getPlayerName() : entry.getFormattedValue();
                } catch (NumberFormatException ignored) {}
            }
        }

        // Try simple format: ends with _player or _value
        if (rest.endsWith("_player")) {
            String catId = rest.substring(0, rest.length() - "_player".length()).toUpperCase();
            HofLeaderboard board = hofManager.getLeaderboard(catId);
            if (board == null) return "";
            HofEntry top = board.getTop();
            return top != null ? top.getPlayerName() : "";
        }
        if (rest.endsWith("_value")) {
            String catId = rest.substring(0, rest.length() - "_value".length()).toUpperCase();
            HofLeaderboard board = hofManager.getLeaderboard(catId);
            if (board == null) return "";
            HofEntry top = board.getTop();
            return top != null ? top.getFormattedValue() : "";
        }

        return null;
    }
}
