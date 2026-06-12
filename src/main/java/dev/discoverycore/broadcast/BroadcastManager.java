package dev.discoverycore.broadcast;

import dev.discoverycore.config.MainConfig;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.logging.Logger;

/**
 * Handles all plugin broadcasts — chat, title, subtitle, actionbar, sound.
 *
 * <p>All message text uses MiniMessage. Must be called from the main thread.
 */
public final class BroadcastManager {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final MainConfig      mainConfig;
    private final MessageConfig   messages;
    private final BroadcastCooldown hofCooldown;
    private final Logger          log;

    public BroadcastManager(
            @NotNull MainConfig mainConfig,
            @NotNull MessageConfig messages,
            @NotNull Logger log) {
        this.mainConfig  = mainConfig;
        this.messages    = messages;
        this.hofCooldown = new BroadcastCooldown(mainConfig.getHofRecordChangeCooldownSeconds());
        this.log         = log;
    }

    // ─── Discovery Broadcast ──────────────────────────────────────────────────

    /**
     * Broadcast a new discovery to the entire server.
     * Must be called from the main thread.
     */
    public void broadcastDiscovery(@NotNull DiscoveryEntry entry) {
        MainConfig.BroadcastConfig cfg = mainConfig.getDiscoveryBroadcast();
        if (!cfg.enabled()) return;

        String player     = entry.getPlayerName();
        String achievement = entry.getAchievementText();
        String category   = entry.getCategory().getDisplayName();
        String object     = entry.getDiscoveryObject();

        if (cfg.chat()) {
            String raw = messages.get("discovery.broadcast-chat",
                    "player", player, "achievement", achievement,
                    "category", category, "object", object);
            Bukkit.broadcast(MM.deserialize(raw));
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (cfg.title() || cfg.subtitle()) {
                String titleRaw    = messages.get("discovery.broadcast-title",
                        "player", player, "object", object);
                String subtitleRaw = messages.get("discovery.broadcast-subtitle",
                        "player", player, "object", object);
                sendTitle(p, cfg, titleRaw, subtitleRaw);
            }
            if (cfg.actionbar()) {
                String abRaw = messages.get("discovery.broadcast-actionbar",
                        "player", player, "object", object);
                p.sendActionBar(MM.deserialize(abRaw));
            }
            playSound(p, cfg.sound(), cfg.soundVolume(), cfg.soundPitch());
        }
    }

    /**
     * Send a private "first discovery" message to the discovering player.
     */
    public void sendPlayerDiscovery(@NotNull Player player, @NotNull DiscoveryEntry entry) {
        String raw = messages.get("discovery.player-first", "object", entry.getDiscoveryObject());
        player.sendMessage(MM.deserialize(raw));
    }

    // ─── HoF Record Change Broadcast ─────────────────────────────────────────

    /**
     * Broadcast a Hall of Fame #1 change.
     * Respects the per-category cooldown.
     */
    public void broadcastHofChange(
            @NotNull HofEntry newTop,
            @NotNull HofCategory category,
            @NotNull String previousHolder) {

        MainConfig.BroadcastConfig cfg = mainConfig.getHofBroadcast();
        if (!cfg.enabled()) return;
        if (!hofCooldown.canBroadcast(category.name())) return;

        hofCooldown.markBroadcast(category.name());

        MainConfig.HofCategoryConfig catCfg = mainConfig.getHofCategoryConfig(category);
        String catDisplay = stripMini(catCfg.displayName());
        String player     = newTop.getPlayerName();
        String value      = newTop.getFormattedValue();

        if (cfg.chat()) {
            String raw = messages.get("halloffame.record-change-chat",
                    "player", player, "previous", previousHolder,
                    "category", catDisplay, "value", value);
            Bukkit.broadcast(MM.deserialize(raw));
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (cfg.title() || cfg.subtitle()) {
                String titleRaw    = messages.get("halloffame.record-change-title",
                        "player", player, "category", catDisplay);
                String subtitleRaw = messages.get("halloffame.record-change-subtitle",
                        "player", player, "category", catDisplay);
                sendTitle(p, cfg, titleRaw, subtitleRaw);
            }
            playSound(p, cfg.sound(), cfg.soundVolume(), cfg.soundPitch());
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private void sendTitle(@NotNull Player player, @NotNull MainConfig.BroadcastConfig cfg,
                           @NotNull String titleRaw, @NotNull String subtitleRaw) {
        Component title    = cfg.title() ? MM.deserialize(titleRaw) : Component.empty();
        Component subtitle = cfg.subtitle() ? MM.deserialize(subtitleRaw) : Component.empty();

        Title.Times times = Title.Times.times(
                Duration.ofMillis(cfg.titleFadeIn() * 50L),
                Duration.ofMillis(cfg.titleStay()   * 50L),
                Duration.ofMillis(cfg.titleFadeOut() * 50L)
        );
        player.showTitle(Title.title(title, subtitle, times));
    }

    private void playSound(@NotNull Player player, @Nullable String soundName,
                           float volume, float pitch) {
        if (soundName == null || soundName.isBlank()) return;
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase().replace('.', '_').replace('-', '_'));
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException ignored) {
            // Unknown sound name — silently skip
        }
    }

    /** Strip MiniMessage tags to get plain text (for embeds in other messages). */
    private String stripMini(String mm) {
        return MiniMessage.miniMessage().stripTags(mm);
    }
}
