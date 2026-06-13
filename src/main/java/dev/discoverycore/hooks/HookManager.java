package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Logger;

/**
 * Loads and manages all optional soft-dependency hooks.
 * Each hook is only initialised if the target plugin is present and enabled.
 */
public final class HookManager {

    private final DiscoveryCorePlugin plugin;
    private final DiscoveryManager   discoveryManager;
    private final HofManager         hofManager;
    private final Logger             log;

    private @Nullable PlaceholderAPIHook placeholderAPI;
    private @Nullable RarityCoreHook     rarityCore;
    private @Nullable VaultHook          vault;
    private @Nullable TownyHook          towny;
    private @Nullable AuraSkillsHook     auraSkills;
    private @Nullable MythicMobsHook     mythicMobs;
    private @Nullable EssentialsHook     essentials;
    private @Nullable EvenMoreFishHook evenMoreFish;
    private @Nullable JobsRebornHook     jobsReborn;
    private @Nullable BankPlusHook       bankPlus;
    private @Nullable CrazyCratesHook    crazyCrates;
    private @Nullable PlayerPointsHook   playerPoints;
    private @Nullable QuickShopHikariHook quickShopHikari;
    private @Nullable TheosisHook theosis;

    public HookManager(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull HofManager hofManager) {
        this.plugin           = plugin;
        this.discoveryManager = discoveryManager;
        this.hofManager       = hofManager;
        this.log              = plugin.getLogger();
    }

    // ─── Load ─────────────────────────────────────────────────────────────────

    public void load() {
        loadVault();
        loadRarityCore();
        loadTowny();
        loadAuraSkills();
        loadMythicMobs();
        loadEssentials();
        loadEvenMoreFish();
        loadJobsReborn();
        loadBankPlus();
        loadCrazyCrates();
        loadPlayerPoints();
        loadQuickShopHikari();
        loadPlaceholderAPI();
        loadTheosis();
    }

    public void unload() {
        if (placeholderAPI != null) placeholderAPI.unload();
        if (theosis != null) theosis.saveData();
        if (evenMoreFish != null) evenMoreFish.saveData();
    }

    // ─── Individual loaders ───────────────────────────────────────────────────

    private void loadVault() {
        if (!isEnabled("Vault")) return;
        try {
            vault = new VaultHook(plugin);
            if (vault.isReady()) {
                hofManager.registerProvider(HofCategory.ECONOMY_BALANCE, vault);
                log.info("[Hook] Vault: economy provider registered.");
            } else {
                vault = null;
                log.warning("[Hook] Vault: no economy plugin found.");
            }
        } catch (Throwable e) {
            log.warning("[Hook] Vault: failed — " + e.getMessage());
        }
    }

    private void loadRarityCore() {
        if (!isEnabled("RarityCore")) return;
        try {
            rarityCore = new RarityCoreHook(discoveryManager, hofManager);
            plugin.getServer().getPluginManager().registerEvents(rarityCore, plugin);
            log.info("[Hook] RarityCore: discovery + HoF providers registered.");
        } catch (Throwable e) {
            log.warning("[Hook] RarityCore: failed — " + e.getMessage());
        }
    }

    private void loadTowny() {
        if (!isEnabled("Towny")) return;
        try {
            towny = new TownyHook(plugin, hofManager);
            log.info("[Hook] Towny: leaderboard providers registered.");
        } catch (Throwable e) {
            log.warning("[Hook] Towny: failed — " + e.getMessage());
        }
    }

    private void loadAuraSkills() {
        if (!isEnabled("AuraSkills")) return;
        try {
            auraSkills = new AuraSkillsHook(plugin, hofManager);
            log.info("[Hook] AuraSkills: leaderboard provider registered.");
        } catch (Throwable e) {
            log.warning("[Hook] AuraSkills: failed — " + e.getMessage());
        }
    }

    private void loadMythicMobs() {
        if (!isEnabled("MythicMobs")) return;
        try {
            mythicMobs = new MythicMobsHook(plugin, discoveryManager);
            plugin.getServer().getPluginManager().registerEvents(mythicMobs, plugin);
            log.info("[Hook] MythicMobs: boss kill listener registered.");
        } catch (Throwable e) {
            log.warning("[Hook] MythicMobs: failed — " + e.getMessage());
        }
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

    private void loadEvenMoreFish() {
        if (!isEnabled("EvenMoreFish")) return;

        try {
            evenMoreFish = new EvenMoreFishHook(
                    plugin,
                    discoveryManager,
                    hofManager
            );

            plugin.getServer().getPluginManager()
                    .registerEvents(evenMoreFish, plugin);

            log.info("[Hook] EvenMoreFish: discovery + HoF providers registered.");

        } catch (Throwable e) {
            log.warning("[Hook] EvenMoreFish: failed — " + e.getMessage());
        }
    }

    private void loadJobsReborn() {
        if (!isEnabled("Jobs")) return;
        try {
            jobsReborn = new JobsRebornHook(plugin, hofManager);
            log.info("[Hook] JobsReborn: leaderboard provider registered.");
        } catch (Throwable e) {
            log.warning("[Hook] JobsReborn: failed — " + e.getMessage());
        }
    }

    private void loadBankPlus() {
        if (!isEnabled("BankPlus")) return;
        try {
            bankPlus = new BankPlusHook(plugin, hofManager);
            log.info("[Hook] BankPlus: leaderboard provider registered.");
        } catch (Throwable e) {
            log.warning("[Hook] BankPlus: failed — " + e.getMessage());
        }
    }

    private void loadCrazyCrates() {
        if (!isEnabled("CrazyCrates")) return;
        try {
            crazyCrates = new CrazyCratesHook(plugin, discoveryManager);
            plugin.getServer().getPluginManager().registerEvents(crazyCrates, plugin);
            crazyCrates.registerRuntimeListener(); // registers prize event dynamically
            log.info("[Hook] CrazyCrates: crate prize discovery listener registered.");
        } catch (Throwable e) {
            log.warning("[Hook] CrazyCrates: failed — " + e.getMessage());
        }
    }

    private void loadPlayerPoints() {
        if (!isEnabled("PlayerPoints")) return;
        try {
            playerPoints = new PlayerPointsHook(plugin, hofManager);
            log.info("[Hook] PlayerPoints: connected.");
        } catch (Throwable e) {
            log.warning("[Hook] PlayerPoints: failed — " + e.getMessage());
        }
    }

    private void loadPlaceholderAPI() {
        if (!isEnabled("PlaceholderAPI")) return;
        try {
            placeholderAPI = new PlaceholderAPIHook(plugin, discoveryManager, hofManager);
            placeholderAPI.register();
            log.info("[Hook] PlaceholderAPI: expansion registered.");
        } catch (Throwable e) {
            log.warning("[Hook] PlaceholderAPI: failed — " + e.getMessage());
        }
    }

    private void loadQuickShopHikari() {
        if (!isEnabled("QuickShop-Hikari")) return;
        try {
            quickShopHikari = new QuickShopHikariHook(plugin, hofManager);
            log.info("[Hook] QuickShop-Hikari: leaderboard providers registered.");
        } catch (Throwable e) {
            log.warning("[Hook] QuickShop-Hikari: failed.");
            e.printStackTrace();
        }
    }

    private void loadTheosis() {
        if (!isEnabled("Theosis")) return;

        try {
            theosis = new TheosisHook(plugin, hofManager);

            plugin.getServer()
                    .getPluginManager()
                    .registerEvents(theosis, plugin);

            log.info("[Hook] Theosis: boss kill provider registered.");
        }
        catch (Throwable e) {
            log.warning("[Hook] Theosis: failed — " + e.getMessage());
        }
}

    

    // ─── Utilities ────────────────────────────────────────────────────────────

    private boolean isEnabled(String name) {
        return plugin.getServer().getPluginManager().isPluginEnabled(name);
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    public boolean hasVault()         { return vault != null; }
    public boolean hasRarityCore()    { return rarityCore != null; }
    public boolean hasTowny()         { return towny != null; }
    public boolean hasAuraSkills()    { return auraSkills != null; }
    public boolean hasMythicMobs()    { return mythicMobs != null; }
    public boolean hasEssentials()    { return essentials != null; }
    public boolean hasEvenMoreFish()  { return evenMoreFish != null; }
    public boolean hasJobsReborn()    { return jobsReborn != null; }
    public boolean hasBankPlus()      { return bankPlus != null; }
    public boolean hasCrazyCrates()   { return crazyCrates != null; }
    public boolean hasPlayerPoints()  { return playerPoints != null; }
    public boolean hasPlaceholderAPI(){ return placeholderAPI != null; }
    public boolean hasQuickShopHikari() { return quickShopHikari != null; }
    public boolean hasTheosis() { return theosis != null; }
    
    @Nullable public VaultHook          getVault()          { return vault; }
    @Nullable public RarityCoreHook     getRarityCore()     { return rarityCore; }
    @Nullable public EssentialsHook     getEssentials()     { return essentials; }
    @Nullable public TheosisHook      getTheosis()      { return theosis; }
}
