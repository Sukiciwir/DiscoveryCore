package dev.discoverycore.hooks;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.*;
import kinkin.theosis.TheosisPlugin;
import kinkin.theosis.modules.bosses.BossService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TheosisHook implements Listener {

    private final DiscoveryCorePlugin plugin;
    private final BossService bossService;

    private final Map<UUID, Integer> bossKills = new ConcurrentHashMap<>();

    public TheosisHook(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull HofManager hofManager
    ) {

        this.plugin = plugin;

        TheosisPlugin theosis =
                (TheosisPlugin) Bukkit.getPluginManager().getPlugin("Theosis");

        Objects.requireNonNull(theosis);

        this.bossService = theosis
                .moduleManager()
                .bossesModule()
                .service();

        hofManager.registerProvider(
                HofCategory.COMBAT_BOSS_KILLS,
                new TheosisBossKillProvider()
        );
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {

        LivingEntity entity = event.getEntity();

        if (!bossService.isBoss(entity)) {
            return;
        }

        Player killer = entity.getKiller();

        if (killer == null) {
            return;
        }

        bossKills.merge(
                killer.getUniqueId(),
                1,
                Integer::sum
        );
    }

    private final class TheosisBossKillProvider implements HofDataProvider {

        @Override
        public @NotNull String getCategoryId() {
            return "theosis_boss_kills";
        }

        @Override
        public @NotNull List<HofEntry> fetchTop(int limit) {

            List<HofEntry> entries = new ArrayList<>();

            bossKills.entrySet()
                    .stream()
                    .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
                    .limit(limit)
                    .forEach(entry -> {

                        OfflinePlayer player =
                                Bukkit.getOfflinePlayer(entry.getKey());

                        entries.add(
                                new HofEntry(
                                        entry.getKey(),
                                        player.getName() != null
                                                ? player.getName()
                                                : "Unknown",
                                        entry.getValue()
                                )
                        );
                    });

            return entries;
        }
    }
}