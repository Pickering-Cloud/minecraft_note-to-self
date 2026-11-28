package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.List;

/**
 * Converts {@link WorldData} to and from JSON text, applying migrations on the way in.
 * Never throws for bad input; the result says what happened.
 */
final class WorldDataCodec {

    static final String SCHEMA_VERSION = "schemaVersion";

    /** Outcome of decoding a file. */
    enum Status {
        /** Read at the current version. */
        OK,
        /** Read from an older version and migrated. */
        MIGRATED,
        /** Written by a newer version of the mod; must not be overwritten. */
        FUTURE_VERSION,
        /** Not valid JSON, or not in a shape this version can read. */
        CORRUPT
    }

    /**
     * @param data        the decoded data, or {@link WorldData#empty()} if not OK or MIGRATED
     * @param fileVersion the schema version found in the file, or 0 if unknown
     * @param error       the cause of a CORRUPT result, otherwise null
     */
    record Decoded(Status status, WorldData data, int fileVersion, Exception error) {

        boolean usable() {
            return status == Status.OK || status == Status.MIGRATED;
        }
    }

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .registerTypeHierarchyAdapter(Condition.class, new ConditionAdapter())
            .registerTypeAdapter(Instant.class, new InstantAdapter())
            .registerTypeAdapter(FiringPolicy.Mode.class, new FiringModeAdapter())
            .create();
    private final Migrator migrator;

    WorldDataCodec() {
        this(Migrations.ALL, WorldData.CURRENT_SCHEMA_VERSION);
    }

    WorldDataCodec(List<Migration> migrations, int currentVersion) {
        this.migrator = new Migrator(migrations, currentVersion);
    }

    /** Encodes data as pretty-printed JSON at the current schema version. */
    String encode(WorldData data) {
        return gson.toJson(data.withSchemaVersion(migrator.targetVersion())) + "\n";
    }

    /** Decodes JSON text, migrating older versions. */
    Decoded decode(String text) {
        JsonObject document;
        int version;
        try {
            JsonElement root = JsonParser.parseString(text);
            if (!root.isJsonObject()) {
                return corrupt(0, new IllegalArgumentException("Top level is not a JSON object"));
            }
            document = root.getAsJsonObject();
            version = readVersion(document);
        } catch (RuntimeException e) {
            return corrupt(0, e);
        }
        if (version < 1) {
            return corrupt(version, new IllegalArgumentException("Invalid schema version " + version));
        }
        if (version > migrator.targetVersion()) {
            return new Decoded(Status.FUTURE_VERSION, WorldData.empty(), version, null);
        }
        try {
            JsonObject migrated = migrator.migrate(document, version);
            WorldData data = gson.fromJson(migrated, WorldData.class);
            if (data == null) {
                return corrupt(version, new IllegalArgumentException("Empty document"));
            }
            WorldData safe = data.normalised().withSchemaVersion(migrator.targetVersion());
            Status status = version < migrator.targetVersion() ? Status.MIGRATED : Status.OK;
            return new Decoded(status, safe, version, null);
        } catch (RuntimeException e) {
            return corrupt(version, e);
        }
    }

    /** A missing version is read as 1, so a hand-written file without one still loads. */
    private static int readVersion(JsonObject document) {
        JsonElement value = document.get(SCHEMA_VERSION);
        if (value == null || value.isJsonNull()) {
            return 1;
        }
        if (!(value instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
            throw new IllegalArgumentException("schemaVersion is not a number");
        }
        return primitive.getAsInt();
    }

    private static Decoded corrupt(int version, Exception error) {
        return new Decoded(Status.CORRUPT, WorldData.empty(), version, error);
    }
}
