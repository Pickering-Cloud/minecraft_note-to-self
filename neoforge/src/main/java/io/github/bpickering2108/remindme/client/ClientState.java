package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.storage.WorldStore;

/**
 * The mod's long-lived objects. Empty if start-up failed, in which case every feature quietly
 * does nothing.
 */
public final class ClientState {

    private static WorldStore store;
    private static NotebookSession session;

    private ClientState() {
    }

    static void init(WorldStore newStore, NotebookSession newSession) {
        store = newStore;
        session = newSession;
    }

    /** The current world's notebook, or null if the mod failed to start. */
    public static NotebookSession session() {
        return session;
    }

    static WorldStore store() {
        return store;
    }
}
