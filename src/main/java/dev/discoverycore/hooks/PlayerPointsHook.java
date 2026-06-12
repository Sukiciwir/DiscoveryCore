package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * PlayerPoints integration (reflection-based).
 *
 * <p>The PlayerPoints HoF leaderboard is registered under a custom category ID
 * since it doesn't map cleanly to one of the built-in {@code HofCategory} values.
 * It is registered as a custom leaderboard in HofManager.
 */
public final class PlayerPointsHook implements HofDataProvider {

    private static final String CATEGORY_ID = "PLAYER_POINTS";

    public PlayerPointsHook(@NotNull JavaPlugin plugin, @NotNull HofManager hofManager) {
        hofManager.registerCustomCategory(CATEGORY_ID,
                "<light_purple><bold>Most Player Points</bold></light_purple>", this);
    }

    @Override @NotNull public String getCategoryId() { return CATEGORY_ID; }

    @Override @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        try {
            // org.black_ixx.playerpoints.PlayerPoints → getInstance() → getAPI() → look(UUID)
            Class<?> ppClass = Class.forName("org.black_ixx.playerpoints.PlayerPoints");
            Method   getInst = ppClass.getMethod("getInstance");
            Object   inst    = getInst.invoke(null);
            Method   getAPI  = inst.getClass().getMethod("getAPI");
            Object   api     = getAPI.invoke(inst);
            Method   look    = api.getClass().getMethod("look", java.util.UUID.class);

            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                try {
                    int points = (int) look.invoke(api, op.getUniqueId());
                    if (points <= 0) continue;
                    String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                    entries.add(new HofEntry(0, op.getUniqueId(), name, points, points + " pts", now));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
