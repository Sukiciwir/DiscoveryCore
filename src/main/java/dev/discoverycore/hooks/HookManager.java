package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Logger;

/**
 * Loads and manages all optional soft-dependency hooks.
 * Temporarily stubbed for V2.5 transition.
 */
public final class HookManager {

    private final DiscoveryCorePlugin plugin;
    private final DiscoveryManager   discoveryManager;
    private final HofManager         hofManager;
    private final Logger             log;

    private @Nullable EssentialsHook essentials;
    private @Nullable CrazyCratesHook crazyCrates;

    public HookManager(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.plugin           = plugin;
        this.discoveryManager = discoveryManager;
        this.hofManager       = hofManager;
        this.log              = plugin.getLogger();
    }

    public void load() {
        // ── Discovery & Event Hooks ──
        loadEssentials();
        loadCrazyCrates();
        loadMythicMobs();
        loadTheosis();
        
        // ── Museum Hall Hooks ──
        dev.discoverycore.halloffame.HofManager hof = plugin.getHofManager();
        if (hof != null) {
            loadVault(hof);
            loadBankPlus(hof);
            loadPlayerPoints(hof);
            loadTowny(hof);
            loadAuraSkills(hof);
            loadJobsReborn(hof);
            loadEvenMoreFish(hof);
        }
    }

    public void unload() {
    }

    private void loadEssentials() {
        if (!isEnabled("Essentials")) return;
        try {
            essentials = new EssentialsHook(plugin);
            log.info("[Hook] Essentials: connected.");
        } catch (Throwable e) {
            log.warning("[Hook] Essentials: failed — " + e.getMessage());
        }
    }

    private void loadCrazyCrates() {
        if (!isEnabled("CrazyCrates")) return;
        try {
            crazyCrates = new CrazyCratesHook(plugin, discoveryManager);
            plugin.getServer().getPluginManager().registerEvents(crazyCrates, plugin);
            crazyCrates.registerRuntimeListener();
            log.info("[Hook] CrazyCrates: crate prize discovery listener registered.");
        } catch (Throwable e) {
            log.warning("[Hook] CrazyCrates: failed — " + e.getMessage());
        }
    }

    private void loadMythicMobs() {
        if (!isEnabled("MythicMobs")) return;
        try {
            new MythicMobsHook(plugin, discoveryManager);
        } catch (Throwable e) {
            log.warning("[Hook] MythicMobs: failed — " + e.getMessage());
        }
    }

    private void loadTheosis() {
        if (!isEnabled("Theosis")) return;
        try {
            new TheosisHook(plugin, discoveryManager);
        } catch (Throwable e) {
            log.warning("[Hook] Theosis: failed — " + e.getMessage());
        }
    }

    // ─── Museum Hall Loaders ──────────────────────────────────────────────────

    private void loadVault(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("Vault")) return;
        var hall = hof.getHall("WEALTH_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.WealthHallManager wh) {
            try { new VaultHook(plugin, wh); } catch (Throwable e) { log.warning("[Hook] Vault: failed — " + e); }
        }
    }

    private void loadBankPlus(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("BankPlus")) return;
        var hall = hof.getHall("WEALTH_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.WealthHallManager wh) {
            try { new BankPlusHook(plugin, wh); } catch (Throwable e) { log.warning("[Hook] BankPlus: failed — " + e); }
        }
    }

    private void loadPlayerPoints(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("PlayerPoints")) return;
        var hall = hof.getHall("WEALTH_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.WealthHallManager wh) {
            try { new PlayerPointsHook(plugin, wh); } catch (Throwable e) { log.warning("[Hook] PlayerPoints: failed — " + e); }
        }
    }

    private void loadTowny(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("Towny")) return;
        var hall = hof.getHall("TOWN_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.TownHallManager th) {
            try { new TownyHook(plugin, th); } catch (Throwable e) { log.warning("[Hook] Towny: failed — " + e); }
        }
    }

    private void loadAuraSkills(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("AuraSkills")) return;
        var hall = hof.getHall("SKILLS_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.SkillsHallManager sh) {
            try { new AuraSkillsHook(plugin, sh); } catch (Throwable e) { log.warning("[Hook] AuraSkills: failed — " + e); }
        }
    }

    private void loadJobsReborn(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("Jobs")) return;
        var hall = hof.getHall("SKILLS_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.SkillsHallManager sh) {
            try { new JobsRebornHook(plugin, sh); } catch (Throwable e) { log.warning("[Hook] JobsReborn: failed — " + e); }
        }
    }

    private void loadEvenMoreFish(dev.discoverycore.halloffame.HofManager hof) {
        if (!isEnabled("EvenMoreFish")) return;
        var hall = hof.getHall("FISHING_HALL");
        if (hall instanceof dev.discoverycore.halloffame.halls.FishingHallManager fh) {
            try { new EvenMoreFishHook(plugin, discoveryManager, fh); } catch (Throwable e) { log.warning("[Hook] EMF: failed — " + e); }
        }
    }

    private boolean isEnabled(String name) {
        return plugin.getServer().getPluginManager().isPluginEnabled(name);
    }
}
