package io.github.bpickering2108.remindme.core.storage;

import io.github.bpickering2108.remindme.core.model.WorldData;

/**
 * What {@link WorldStore#load} found. The data is always usable; the status says where it came
 * from and the {@code writable} flag says whether saving is allowed.
 *
 * @param data     the world's data, never null
 * @param status   how it was obtained
 * @param writable false when saving could destroy data this version cannot read
 */
public record LoadResult(WorldData data, Status status, boolean writable) {

    /** How the data was obtained. */
    public enum Status {
        /** No file yet: a fresh, empty notebook. */
        NEW,
        /** Loaded normally. */
        LOADED,
        /** Loaded from an older format and upgraded. The original was kept as a copy. */
        MIGRATED,
        /** The main file was unreadable and was moved aside; the previous good copy was loaded. */
        RECOVERED_FROM_BACKUP,
        /** The main file and its backup were unreadable and were moved aside; started fresh. */
        RECOVERED_FRESH,
        /** Written by a newer version of the mod. Shown empty and never overwritten. */
        FUTURE_VERSION,
        /** The file could not be read (for example it is locked). Shown empty and never overwritten. */
        UNREADABLE
    }
}
