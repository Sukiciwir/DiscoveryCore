package dev.discoverycore.broadcast;

import dev.discoverycore.config.MainConfig;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-category broadcast cooldowns to prevent spam when the Hall of Fame
 * changes rapidly.
 */
public final class BroadcastCooldown {

    /** category-id → epoch-ms of last broadcast */
    private final Map<String, Long> lastBroadcast = new ConcurrentHashMap<>();
    private final int cooldownSeconds;

    public BroadcastCooldown(int cooldownSeconds) {
        this.cooldownSeconds = Math.max(0, cooldownSeconds);
    }

    /**
     * @param categoryId category being checked
     * @return {@code true} if enough time has elapsed since the last broadcast for this category
     */
    public boolean canBroadcast(@NotNull String categoryId) {
        if (cooldownSeconds == 0) return true;
        long last = lastBroadcast.getOrDefault(categoryId, 0L);
        return System.currentTimeMillis() - last >= (long) cooldownSeconds * 1000L;
    }

    /** Record that a broadcast just happened for the given category. */
    public void markBroadcast(@NotNull String categoryId) {
        lastBroadcast.put(categoryId, System.currentTimeMillis());
    }

    public int getCooldownSeconds() { return cooldownSeconds; }
}
