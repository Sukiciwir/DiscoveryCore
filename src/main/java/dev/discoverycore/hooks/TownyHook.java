package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Towny integration — provides leaderboards for:
 * <ul>
 *   <li>{@code TOWNY_TOWN_SIZE} — town block count</li>
 *   <li>{@code TOWNY_NATION_SIZE} — nation town count</li>
 *   <li>{@code TOWNY_RESIDENTS} — town resident count</li>
 * </ul>
 */
public final class TownyHook {

    public TownyHook(@NotNull JavaPlugin plugin, @NotNull HofManager hofManager) {
        hofManager.registerProvider(HofCategory.TOWNY_TOWN_SIZE,   new TownSizeProvider());
        hofManager.registerProvider(HofCategory.TOWNY_NATION_SIZE, new NationSizeProvider());
        hofManager.registerProvider(HofCategory.TOWNY_RESIDENTS,   new ResidentProvider());
    }

    // ─── Town Size (blocks) ───────────────────────────────────────────────────

    private static class TownSizeProvider implements HofDataProvider {
        @Override @NotNull public String getCategoryId() { return HofCategory.TOWNY_TOWN_SIZE.name(); }

        @Override @NotNull
        public List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            try {
                for (Town town : TownyAPI.getInstance().getTowns()) {
                    int blocks = town.getTownBlocks().size();
                    if (blocks == 0) continue;
                    UUID uuid = town.getMayor() != null ? town.getMayor().getUUID() : UUID.randomUUID();
                    String name = town.getName();
                    entries.add(new HofEntry(0, uuid, name, blocks, blocks + " blocks", now));
                }
            } catch (Throwable ignored) {}
            return sortAndLimit(entries, limit);
        }
    }

    // ─── Nation Size (towns) ──────────────────────────────────────────────────

    private static class NationSizeProvider implements HofDataProvider {
        @Override @NotNull public String getCategoryId() { return HofCategory.TOWNY_NATION_SIZE.name(); }

        @Override @NotNull
        public List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            try {
                for (Nation nation : TownyAPI.getInstance().getNations()) {
                    int towns = nation.getTowns().size();
                    if (towns == 0) continue;
                    UUID uuid = nation.getKing() != null ? nation.getKing().getUUID() : UUID.randomUUID();
                    String name = nation.getName();
                    entries.add(new HofEntry(0, uuid, name, towns, towns + " towns", now));
                }
            } catch (Throwable ignored) {}
            return sortAndLimit(entries, limit);
        }
    }

    // ─── Residents (town resident count) ─────────────────────────────────────

    private static class ResidentProvider implements HofDataProvider {
        @Override @NotNull public String getCategoryId() { return HofCategory.TOWNY_RESIDENTS.name(); }

        @Override @NotNull
        public List<HofEntry> fetchTop(int limit) {
            List<HofEntry> entries = new ArrayList<>();
            long now = System.currentTimeMillis();
            try {
                for (Town town : TownyAPI.getInstance().getTowns()) {
                    int residents = town.getResidents().size();
                    if (residents == 0) continue;
                    UUID uuid = town.getMayor() != null ? town.getMayor().getUUID() : UUID.randomUUID();
                    String name = town.getName();
                    entries.add(new HofEntry(0, uuid, name, residents, residents + " residents", now));
                }
            } catch (Throwable ignored) {}
            return sortAndLimit(entries, limit);
        }
    }

    // ─── Shared helper ────────────────────────────────────────────────────────

    private static List<HofEntry> sortAndLimit(List<HofEntry> entries, int limit) {
        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
