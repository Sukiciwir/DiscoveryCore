package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import dev.aurelium.auraskills.api.user.SkillsUser;
import dev.aurelium.auraskills.api.AuraSkillsApi;
import dev.aurelium.auraskills.api.user.SkillsUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * AuraSkills integration — provides the {@code SKILLS_AURA} leaderboard.
 */
public final class AuraSkillsHook implements HofDataProvider {

    private final AuraSkillsApi api;
    private JavaPlugin plugin;
    
    public AuraSkillsHook(@NotNull JavaPlugin plugin, @NotNull HofManager hofManager) {
        this.api = AuraSkillsApi.get();
        hofManager.registerProvider(HofCategory.SKILLS_AURA, this);
    }

    @Override
    @NotNull
    public String getCategoryId() { return HofCategory.SKILLS_AURA.name(); }

    @Override
    @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        // Safe RAM check: Loop through online players to avoid database lag spikes
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                SkillsUser user = api.getUser(player.getUniqueId());
                if (user == null) continue;

                double power = user.getPowerLevel();
                if (power <= 0) continue;

                entries.add(new HofEntry(
                    0, 
                    player.getUniqueId(), 
                    player.getName(), 
                    power,
                    String.format("%.0f power", power), 
                    now
                ));
            } catch (Throwable ignored) {}
        }

        // Sort positions accurately
        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) {
            entries = entries.subList(0, limit);
        }
        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setRank(i + 1);
        }

        return entries;
    }
}