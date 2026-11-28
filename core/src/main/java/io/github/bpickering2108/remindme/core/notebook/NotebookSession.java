package io.github.bpickering2108.remindme.core.notebook;

import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.storage.LoadResult;
import io.github.bpickering2108.remindme.core.storage.WorldStore;
import java.time.Clock;
import java.time.Instant;
import java.util.function.UnaryOperator;

/**
 * The notebook of the world the player is currently in. The adapter opens it on joining a world
 * and closes it on leaving; screens and commands read and change it in between.
 *
 * <p>Not thread-safe: use it from the game's main thread only. Saving happens on the store's
 * background thread from immutable snapshots.
 */
public final class NotebookSession {

    private final WorldStore store;
    private final Clock clock;

    private String key;
    private WorldData data = WorldData.empty();
    private LoadResult.Status status;
    private boolean writable;

    public NotebookSession(WorldStore store) {
        this(store, Clock.systemUTC());
    }

    NotebookSession(WorldStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /** Loads the notebook for a world, closing any open one first. */
    public void open(String worldKey) {
        close();
        LoadResult result = store.load(worldKey);
        key = worldKey;
        data = result.data();
        status = result.status();
        writable = result.writable();
    }

    /** Writes any unsaved change and forgets the world. Safe to call when nothing is open. */
    public void close() {
        store.flush();
        key = null;
        data = WorldData.empty();
        status = null;
        writable = false;
    }

    /** True while the player is in a world. */
    public boolean isOpen() {
        return key != null;
    }

    /** True if notes can be changed: a world is open and its file was loaded safely. */
    public boolean canEdit() {
        return isOpen() && writable;
    }

    /** The current world's key, or null. */
    public String key() {
        return key;
    }

    /** How the current notebook was loaded, or null when none is open. */
    public LoadResult.Status status() {
        return status;
    }

    /** The current data; empty when no world is open. Never null. */
    public WorldData data() {
        return data;
    }

    /** The current time, for timestamps. */
    public Instant now() {
        return clock.instant();
    }

    /**
     * Applies a change and schedules a save if anything changed.
     *
     * @return false if editing is not possible right now (see {@link #canEdit()})
     */
    public boolean update(UnaryOperator<WorldData> change) {
        if (!canEdit()) {
            return false;
        }
        WorldData changed = change.apply(data);
        if (changed != null && !changed.equals(data)) {
            data = changed;
            store.requestSave(key, changed);
        }
        return true;
    }
}
