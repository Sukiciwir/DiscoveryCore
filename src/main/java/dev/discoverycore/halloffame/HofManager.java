package dev.discoverycore.halloffame;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.config.MainConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Manages all specialized Museum Halls (The Monument of the Server).
 */
public class HofManager {

    private final DiscoveryCorePlugin plugin;
    private final MainConfig config;
    private final Logger log;
    
    private final Map<String, MuseumHall> halls = new LinkedHashMap<>();

    public HofManager(@NotNull DiscoveryCorePlugin plugin, @NotNull MainConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.log = plugin.getLogger();
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    public void load() {
        halls.values().forEach(MuseumHall::init);
        log.info("[HoF] " + halls.size() + " Museum Halls initialised.");
    }

    public void close() {
        halls.values().forEach(MuseumHall::close);
    }

    // ─── Registration ─────────────────────────────────────────────────────────

    public void registerHall(@NotNull MuseumHall hall) {
        if (halls.containsKey(hall.getHallId())) {
            log.warning("[HoF] Hall '" + hall.getHallId() + "' already registered!");
            return;
        }
        halls.put(hall.getHallId(), hall);
        log.info("[HoF] Registered Museum Hall: " + hall.getDisplayName());
    }

    // ─── Queries ──────────────────────────────────────────────────────────────

    @Nullable
    public MuseumHall getHall(@NotNull String hallId) {
        return halls.get(hallId.toUpperCase());
    }

    @NotNull
    public Collection<MuseumHall> getAllHalls() {
        return Collections.unmodifiableCollection(halls.values());
    }

    /** Force-refresh a specific hall. */
    public void forceRefresh(@NotNull String hallId) {
        MuseumHall hall = getHall(hallId);
        if (hall != null) hall.refresh();
    }

    /** Force-refresh all halls. */
    public void forceRefreshAll() {
        halls.values().forEach(MuseumHall::refresh);
    }
}
