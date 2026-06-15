package dev.discoverycore.halloffame;

import org.jetbrains.annotations.NotNull;

/**
 * Base interface for specialized Museum Halls in HallOfFameCore.
 */
public interface MuseumHall {
    
    @NotNull
    String getHallId();
    
    @NotNull
    String getDisplayName();
    
    /** Initializes the hall (e.g. prepares dedicated storage). */
    void init();
    
    /** Refreshes the display data from storage. */
    void refresh();
    
    /** Called when the plugin is shutting down. */
    void close();
    
    /** Gets the top entries for this hall. */
    @NotNull
    java.util.List<HallEntry> getTopEntries();
    
    /** Providers can supply entries dynamically during refresh. */
    interface DataProvider {
        @NotNull java.util.List<HallEntry> fetchEntries();
    }
    
    /** Registers a provider for this hall. */
    void addDataProvider(@NotNull DataProvider provider);
}
