package dev.discoverycore.hooks;

import dev.aurelium.auraskills.api.AuraSkillsApi;
import dev.aurelium.auraskills.api.skill.Skill;
import dev.aurelium.auraskills.api.skill.Skills;
import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.halls.SkillsHallManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class AuraSkillsHook {

    public AuraSkillsHook(@NotNull DiscoveryCorePlugin plugin, @NotNull SkillsHallManager skillsHall) {
        if (Bukkit.getPluginManager().getPlugin("AuraSkills") == null) return;

        plugin.getLogger().info("[Hook] AuraSkills: connected. Injecting into Skills Hall.");

        skillsHall.addDataProvider(() -> {
            List<HallEntry> entries = new ArrayList<>();
            AuraSkillsApi api = AuraSkillsApi.get();
            
            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                if (op.hasPlayedBefore() && op.getName() != null) {
                    var user = api.getUser(op.getUniqueId());
                    if (user != null) {
                        // Total Power Level
                        double power = user.getPowerLevel();
                        if (power > 0) {
                            entries.add(new HallEntry(
                                    op.getUniqueId(),
                                    op.getName(),
                                    power,
                                    "Power " + (int) power,
                                    "AuraSkills Power Level"
                            ));
                        }
                        // We could also do individual skills, but Power Level is best for overall hall
                    }
                }
            }
            return entries;
        });
    }
}
