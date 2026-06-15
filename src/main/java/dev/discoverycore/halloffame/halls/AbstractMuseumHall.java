package dev.discoverycore.halloffame.halls;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.halloffame.HallEntry;
import dev.discoverycore.halloffame.MuseumHall;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

public abstract class AbstractMuseumHall implements MuseumHall {

    protected final DiscoveryCorePlugin plugin;
    protected final Logger log;
    
    private final String hallId;
    private final String displayName;
    
    private final List<DataProvider> providers = new ArrayList<>();
    private List<HallEntry> cachedEntries = Collections.emptyList();

    public AbstractMuseumHall(@NotNull DiscoveryCorePlugin plugin, @NotNull String hallId, @NotNull String displayName) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        this.hallId = hallId;
        this.displayName = displayName;
    }

    @Override
    public @NotNull String getHallId() {
        return hallId;
    }

    @Override
    public @NotNull String getDisplayName() {
        return displayName;
    }

    @Override
    public void init() {
        // Override if specific DB/setup needed
    }

    @Override
    public void refresh() {
        List<HallEntry> next = new ArrayList<>();
        for (DataProvider p : providers) {
            try {
                next.addAll(p.fetchEntries());
            } catch (Throwable t) {
                log.warning("[MuseumHall] Provider error in " + hallId + ": " + t.getMessage());
            }
        }
        
        // Combine entries for the same player, if they sum up
        next = aggregate(next);
        
        Collections.sort(next);
        this.cachedEntries = next;
    }
    
    /**
     * Gives subclasses a chance to aggregate/sum entries from multiple providers.
     * By default, just returns the list.
     */
    protected List<HallEntry> aggregate(List<HallEntry> raw) {
        return raw;
    }

    @Override
    public void close() {
        providers.clear();
    }

    @Override
    public @NotNull List<HallEntry> getTopEntries() {
        return cachedEntries;
    }

    @Override
    public void addDataProvider(@NotNull DataProvider provider) {
        providers.add(provider);
    }
}
