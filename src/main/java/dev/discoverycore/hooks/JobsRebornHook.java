package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.halls.SkillsHallManager;
import org.jetbrains.annotations.NotNull;

public final class JobsRebornHook {

    public JobsRebornHook(@NotNull DiscoveryCorePlugin plugin, @NotNull SkillsHallManager skillsHall) {
        plugin.getLogger().info("[Hook] JobsReborn: stub loaded.");
        // Implementation disabled due to missing API dependency. Use reflection in future.
    }
}
