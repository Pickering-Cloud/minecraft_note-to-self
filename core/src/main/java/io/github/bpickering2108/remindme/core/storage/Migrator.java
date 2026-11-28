package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Applies migrations in order to bring a stored document up to the target schema version. */
final class Migrator {

    private final Map<Integer, Migration> byFromVersion = new HashMap<>();
    private final int targetVersion;

    /**
     * @throws IllegalArgumentException if the migrations do not form a chain from version 1 to the target
     */
    Migrator(List<Migration> migrations, int targetVersion) {
        this.targetVersion = targetVersion;
        for (Migration migration : migrations) {
            if (byFromVersion.put(migration.fromVersion(), migration) != null) {
                throw new IllegalArgumentException("Two migrations from version " + migration.fromVersion());
            }
        }
        for (int version = 1; version < targetVersion; version++) {
            if (!byFromVersion.containsKey(version)) {
                throw new IllegalArgumentException("No migration from version " + version);
            }
        }
    }

    int targetVersion() {
        return targetVersion;
    }

    /**
     * Migrates a document from {@code fromVersion} to the target version.
     *
     * @throws IllegalArgumentException if {@code fromVersion} is below 1 or above the target
     */
    JsonObject migrate(JsonObject document, int fromVersion) {
        if (fromVersion < 1 || fromVersion > targetVersion) {
            throw new IllegalArgumentException("Cannot migrate from version " + fromVersion);
        }
        JsonObject current = document;
        for (int version = fromVersion; version < targetVersion; version++) {
            current = byFromVersion.get(version).apply(current);
            current.addProperty(WorldDataCodec.SCHEMA_VERSION, version + 1);
        }
        return current;
    }
}
