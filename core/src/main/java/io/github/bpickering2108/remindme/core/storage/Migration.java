package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.JsonObject;

/**
 * Upgrades stored JSON from one schema version to the next. Migrations work on raw JSON, not
 * on the model, so old formats never need model classes of their own.
 *
 * <p>To change the storage format: bump {@code WorldData.CURRENT_SCHEMA_VERSION}, add a
 * migration from the previous version to {@link Migrations#ALL}, and add a test.
 */
public interface Migration {

    /** The version this migration reads. It produces {@code fromVersion() + 1}. */
    int fromVersion();

    /**
     * Transforms the document in place or returns a new one. Need not set {@code schemaVersion};
     * the migrator does that.
     */
    JsonObject apply(JsonObject document);
}
