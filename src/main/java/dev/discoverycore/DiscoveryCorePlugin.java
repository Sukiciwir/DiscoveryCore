package dev.discoverycore;

import dev.discoverycore.api.DiscoveryCoreAPI;
import dev.discoverycore.broadcast.BroadcastManager;
import dev.discoverycore.command.DiscoveryCommand;
import dev.discoverycore.command.HofCommand;
import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryListener;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.gui.GUIListener;
import dev.discoverycore.gui.MainMenuGUI;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofManager;
import dev.discoverycore.halloffame.providers.PlaytimeProvider;
import dev.discoverycore.halloffame.providers.VanillaStatProvider;
import dev.discoverycore.hooks.HookManager;
import dev.discoverycore.storage.MigrationUtil;
import dev.discoverycore.storage.SqliteBackend;
import dev.discoverycore.storage.StorageBackend;
import dev.discoverycore.storage.YamlBackend;
import org.bukkit.Statistic;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;

/**
 * DiscoveryCore — Server History and Hall of Fame plugin for Paper 1.21.
 *
 * <p>Boot order:
 * <ol>
 *   <li>Config + Messages</li>
 *   <li>Storage (SQLite → YAML fallback + migration)</li>
 *   <li>DiscoveryManager</li>
 *   <li>HofManager</li>
 *   <li>BroadcastManager</li>
 *   <li>GUI</li>
 *   <li>Commands</li>
 *   <li>Vanilla Listeners</li>
 *   <li>HookManager (after all systems ready)</li>
 *   <li>HoF refresh scheduler</li>
 *   <li>Public API</li>
 * </ol>
 */
public final class DiscoveryCorePlugin extends JavaPlugin {

    // ─── Systems ──────────────────────────────────────────────────────────────
    private MainConfig        mainConfig;
    private MessageConfig     messageConfig;
    private StorageBackend    storage;
    private DiscoveryManager  discoveryManager;
    private HofManager        hofManager;
    private BroadcastManager  broadcastManager;
    private MainMenuGUI       mainMenuGUI;
    private HookManager       hookManager;

    private FileConfiguration categoriesConfig;

    // ─── Enable ───────────────────────────────────────────────────────────────

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();

        // 1. Resources
        saveDefaultConfig();
        saveResource("messages.yml", false);
        saveResource("categories.yml", false);

        // 2. Config
        mainConfig    = new MainConfig(getLogger());
        messageConfig = new MessageConfig();
        loadConfigs();

        // 3. Storage
        initStorage();

        // 4. Discovery system
        discoveryManager = new DiscoveryManager(this, mainConfig, storage);
        discoveryManager.load();

        // 5. HoF system
        hofManager = new HofManager(this, mainConfig);
        hofManager.load();

        // 6. Broadcast (wires into Discovery + HoF)
        broadcastManager = new BroadcastManager(mainConfig, messageConfig, getLogger());
        discoveryManager.setBroadcastManager(broadcastManager);
        hofManager.setBroadcastManager(broadcastManager);

        // 7. GUI
        mainMenuGUI = new MainMenuGUI(mainConfig, messageConfig, discoveryManager, hofManager);

        // 8. Commands
        registerCommands();

        // 9. Listeners
        registerListeners();

        // 10. Hooks (after all core systems are ready)
        hookManager = new HookManager(this, discoveryManager, hofManager);
        hookManager.load();

        // 11. Start HoF refresh scheduler (after hooks register providers)
        hofManager.startRefreshTask();

        // 12. Public API
        DiscoveryCoreAPI.init(this);

        long elapsed = System.currentTimeMillis() - start;
        getLogger().info("DiscoveryCore v" + getDescription().getVersion()
                + " enabled in " + elapsed + "ms — "
                + discoveryManager.getTotalCount() + " discoveries loaded, "
                + hofManager.getActiveLeaderboardCount() + " leaderboards active.");
    }

    // ─── Disable ──────────────────────────────────────────────────────────────

    @Override
    public void onDisable() {
        // Stop HoF refresh scheduler
        if (hofManager != null) hofManager.stopRefreshTask();

        // Unregister hooks (PAPI etc.)
        if (hookManager != null) hookManager.unload();

        // Close storage
        if (storage != null) storage.close();

        // Unregister API
        DiscoveryCoreAPI.shutdown();

        getLogger().info("DiscoveryCore disabled.");
    }

    // ─── Reload ───────────────────────────────────────────────────────────────

    /**
     * Full config reload — called by {@code /discovery reload} and {@code /hof reload}.
     */
    public void reload() {
        reloadConfig();
        loadConfigs();

        // Reload HoF schedule (restart with new interval)
        if (hofManager != null) {
            hofManager.stopRefreshTask();
            hofManager.startRefreshTask();
        }

        // Reload discovery type definitions
        if (discoveryManager != null) discoveryManager.load();

        getLogger().info("DiscoveryCore config reloaded.");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private void loadConfigs() {
        mainConfig.reload(getConfig());
        messageConfig.reload(getMessageConfig());
        categoriesConfig = YamlConfiguration.loadConfiguration(
                new File(getDataFolder(), "categories.yml"));
    }

    private FileConfiguration getMessageConfig() {
        File file = new File(getDataFolder(), "messages.yml");
        return YamlConfiguration.loadConfiguration(file);
    }

    private void initStorage() {
        String storageType = mainConfig.getStorageType();
        File   dataFolder  = new File(getDataFolder(), "data");

        if ("YAML".equalsIgnoreCase(storageType)) {
            YamlBackend yaml = new YamlBackend(dataFolder, getLogger());
            try { yaml.init(); } catch (Exception e) {
                getLogger().severe("Failed to initialise YAML storage: " + e.getMessage());
            }
            storage = yaml;
            return;
        }

        // SQLite (default)
        SqliteBackend sqlite = new SqliteBackend(dataFolder, getLogger());
        try {
            sqlite.init();
        } catch (Exception e) {
            getLogger().severe("Failed to initialise SQLite storage: " + e.getMessage()
                    + " — falling back to YAML.");
            YamlBackend yaml = new YamlBackend(dataFolder, getLogger());
            try { yaml.init(); } catch (Exception ex) {
                getLogger().severe("Both storage backends failed! " + ex.getMessage());
            }
            storage = yaml;
            return;
        }
        storage = sqlite;

        // Auto-migration
        if (mainConfig.isAutoMigrate()) {
            File yamlFile = new File(dataFolder, "discoveries.yml");
            if (yamlFile.exists()) {
                YamlBackend yamlSource = new YamlBackend(dataFolder, getLogger());
                yamlSource.init();
                MigrationUtil.migrate(yamlSource, sqlite, dataFolder, getLogger());
            }
        }
    }

    private void registerCommands() {
        DiscoveryCommand discoveryCmd = new DiscoveryCommand(
                this, messageConfig, discoveryManager, mainMenuGUI);
        getCommand("discovery").setExecutor(discoveryCmd);
        getCommand("discovery").setTabCompleter(discoveryCmd);

        HofCommand hofCmd = new HofCommand(this, messageConfig, hofManager, mainMenuGUI);
        getCommand("halloffame").setExecutor(hofCmd);
        getCommand("halloffame").setTabCompleter(hofCmd);
    }

    private void registerListeners() {
        PluginManager pm = getServer().getPluginManager();

        // Vanilla discovery events (dragon, wither, world entry, etc.)
        pm.registerEvents(new DiscoveryListener(this, discoveryManager), this);

        // Vanilla HoF providers (kills, deaths, fishing — no plugin needed)
        registerVanillaHofProviders();

        // GUI click handler
        pm.registerEvents(new GUIListener(mainMenuGUI), this);
    }

    /**
     * Register HoF providers that use vanilla Bukkit statistics (no plugin required).
     */
    private void registerVanillaHofProviders() {
        // COMBAT_KILLS: Statistic.PLAYER_KILLS
        hofManager.registerProvider(HofCategory.COMBAT_KILLS,
                new VanillaStatProvider(HofCategory.COMBAT_KILLS, Statistic.PLAYER_KILLS, "%d kills"));

        // COMBAT_DEATHS: Statistic.DEATHS
        hofManager.registerProvider(HofCategory.COMBAT_DEATHS,
                new VanillaStatProvider(HofCategory.COMBAT_DEATHS, Statistic.DEATHS, "%d deaths"));

        // FISHING_TOTAL is covered by EvenMoreFishHook (falls back to vanilla)
        // Register it here too as backup (hook will overwrite if EMF is loaded)
        hofManager.registerProvider(HofCategory.FISHING_TOTAL,
                new VanillaStatProvider(HofCategory.FISHING_TOTAL, Statistic.FISH_CAUGHT, "%d fish"));

        // PLAYTIME: Statistic.PLAY_ONE_MINUTE (ticks → hours)
        hofManager.registerProvider(HofCategory.PLAYTIME, new PlaytimeProvider());
    }

    // ─── Getters (for hooks and API) ───────────────────────────────────────────

    @NotNull public MainConfig        getMainConfig()        { return mainConfig; }
    @NotNull public MessageConfig     getMessageConfig2()    { return messageConfig; }
    @NotNull public StorageBackend    getStorage()           { return storage; }
    @NotNull public DiscoveryManager  getDiscoveryManager()  { return discoveryManager; }
    @NotNull public HofManager        getHofManager()        { return hofManager; }
    @NotNull public BroadcastManager  getBroadcastManager()  { return broadcastManager; }
    @NotNull public MainMenuGUI       getMainMenuGUI()       { return mainMenuGUI; }
    @NotNull public HookManager       getHookManager()       { return hookManager; }
    @NotNull public FileConfiguration getCategoriesConfig()  { return categoriesConfig; }
}
