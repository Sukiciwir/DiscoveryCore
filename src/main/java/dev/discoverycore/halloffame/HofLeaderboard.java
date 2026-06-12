package dev.discoverycore.halloffame;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe leaderboard for one {@link HofCategory}.
 *
 * <p>Internally holds a sorted snapshot of {@link HofEntry} objects.
 * A {@link HofDataProvider} supplies data; the leaderboard updates by calling
 * {@link #refresh()}.
 */
public class HofLeaderboard {

    private final HofCategory     category;
    private final int             maxEntries;
    private final ReadWriteLock   lock = new ReentrantReadWriteLock();

    private @Nullable HofDataProvider provider;
    private List<HofEntry>            entries = Collections.emptyList();

    /** Name of the previous #1 player (used to detect record changes). */
    private @Nullable String previousTopPlayer;

    private long lastRefreshed = 0L;

    public HofLeaderboard(@NotNull HofCategory category, int maxEntries) {
        this.category   = category;
        this.maxEntries = maxEntries;
    }

    // ─── Provider ─────────────────────────────────────────────────────────────

    public void setProvider(@NotNull HofDataProvider provider) {
        this.provider = provider;
    }

    public boolean hasProvider() { return provider != null; }

    // ─── Refresh ──────────────────────────────────────────────────────────────

    /**
     * Re-fetch data from the provider and update the internal snapshot.
     *
     * @return {@code true} if the #1 player changed (triggers broadcast)
     */
    public boolean refresh() {
        if (provider == null) return false;

        List<HofEntry> fresh;
        try {
            fresh = new ArrayList<>(provider.fetchTop(maxEntries));
        } catch (Exception e) {
            // Provider threw — leave old data intact
            return false;
        }

        // Assign ranks
        for (int i = 0; i < fresh.size(); i++) {
            fresh.get(i).setRank(i + 1);
        }

        String newTop = fresh.isEmpty() ? null : fresh.get(0).getPlayerName();
        boolean changed = !java.util.Objects.equals(previousTopPlayer, newTop)
                && previousTopPlayer != null; // don't broadcast on first load

        lock.writeLock().lock();
        try {
            entries           = Collections.unmodifiableList(fresh);
            previousTopPlayer = newTop;
            lastRefreshed     = System.currentTimeMillis();
        } finally {
            lock.writeLock().unlock();
        }

        return changed;
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    @NotNull
    public List<HofEntry> getEntries() {
        lock.readLock().lock();
        try {
            return entries;
        } finally {
            lock.readLock().unlock();
        }
    }

    @Nullable
    public HofEntry getTop() {
        lock.readLock().lock();
        try {
            return entries.isEmpty() ? null : entries.get(0);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Nullable
    public HofEntry getEntry(int rank) {
        lock.readLock().lock();
        try {
            if (rank < 1 || rank > entries.size()) return null;
            return entries.get(rank - 1);
        } finally {
            lock.readLock().unlock();
        }
    }

    @NotNull  public HofCategory getCategory()     { return category; }
    public int                   getMaxEntries()   { return maxEntries; }
    public long                  getLastRefreshed(){ return lastRefreshed; }
    @Nullable public String      getPreviousTop()  { return previousTopPlayer; }

    public boolean isEmpty() {
        lock.readLock().lock();
        try { return entries.isEmpty(); } finally { lock.readLock().unlock(); }
    }

    public int size() {
        lock.readLock().lock();
        try { return entries.size(); } finally { lock.readLock().unlock(); }
    }
}
