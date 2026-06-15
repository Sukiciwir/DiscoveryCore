package dev.discoverycore.api.events;

import dev.discoverycore.discovery.DiscoveryCategory;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryRarity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a new discovery is permanently recorded.
 * This is an ecosystem-wide event listened to by HallOfFameCore, ChronicleCore, and DiscordBridge.
 */
public class DiscoveryUnlockedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final DiscoveryEntry entry;

    public DiscoveryUnlockedEvent(boolean isAsync, @NotNull Player player, @NotNull DiscoveryEntry entry) {
        super(isAsync);
        this.player = player;
        this.entry = entry;
    }

    @NotNull
    public Player getPlayer() {
        return player;
    }

    @NotNull
    public DiscoveryEntry getEntry() {
        return entry;
    }

    @NotNull
    public String getDiscoveryId() {
        return entry.getTypeKey();
    }

    @NotNull
    public DiscoveryCategory getCategory() {
        return entry.getCategory();
    }

    @NotNull
    public DiscoveryRarity getRarity() {
        return entry.getRarity();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
