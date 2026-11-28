package io.github.bpickering2108.remindme.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.util.List;
import org.junit.jupiter.api.Test;

class MigrationTest {

    /** Test-only format change: version 1 called the goal "goalText"; version 2 calls it "goal". */
    static final Migration RENAME_GOAL = migration(1, document -> {
        if (document.has("goalText")) {
            document.add("goal", document.remove("goalText"));
        }
        return document;
    });

    /** Test-only format change: version 3 upper-cases the goal. */
    static final Migration SHOUT_GOAL = migration(2, document -> {
        document.addProperty("goal", document.get("goal").getAsString().toUpperCase());
        return document;
    });

    @Test
    void productionMigrationsReachTheCurrentVersion() {
        Migrator migrator = new Migrator(Migrations.ALL, WorldData.CURRENT_SCHEMA_VERSION);

        assertEquals(WorldData.CURRENT_SCHEMA_VERSION, migrator.targetVersion());
    }

    @Test
    void migrationsRunInOrderAndSetTheVersion() {
        Migrator migrator = new Migrator(List.of(SHOUT_GOAL, RENAME_GOAL), 3);
        JsonObject document = JsonParser.parseString("{\"schemaVersion\": 1, \"goalText\": \"dig\"}").getAsJsonObject();

        JsonObject result = migrator.migrate(document, 1);

        assertEquals("DIG", result.get("goal").getAsString());
        assertFalse(result.has("goalText"));
        assertEquals(3, result.get("schemaVersion").getAsInt());
    }

    @Test
    void migrationStartsFromTheFileVersion() {
        Migrator migrator = new Migrator(List.of(RENAME_GOAL, SHOUT_GOAL), 3);
        JsonObject document = JsonParser.parseString("{\"schemaVersion\": 2, \"goal\": \"dig\"}").getAsJsonObject();

        assertEquals("DIG", migrator.migrate(document, 2).get("goal").getAsString());
    }

    @Test
    void brokenChainIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Migrator(List.of(SHOUT_GOAL), 3));
        assertThrows(IllegalArgumentException.class, () -> new Migrator(List.of(RENAME_GOAL, RENAME_GOAL), 2));
    }

    @Test
    void codecMigratesOldFilesAndReportsIt() {
        WorldDataCodec codec = new WorldDataCodec(List.of(RENAME_GOAL), 2);

        WorldDataCodec.Decoded decoded = codec.decode("{\"schemaVersion\": 1, \"goalText\": \"build a base\"}");

        assertEquals(WorldDataCodec.Status.MIGRATED, decoded.status());
        assertEquals(1, decoded.fileVersion());
        assertEquals("build a base", decoded.data().goal());
        assertEquals(2, decoded.data().schemaVersion());
        assertTrue(codec.encode(decoded.data()).contains("\"schemaVersion\": 2"));
    }

    @Test
    void failingMigrationIsReportedAsCorrupt() {
        Migration explodes = migration(1, document -> {
            throw new IllegalStateException("boom");
        });
        WorldDataCodec codec = new WorldDataCodec(List.of(explodes), 2);

        assertEquals(WorldDataCodec.Status.CORRUPT, codec.decode("{\"schemaVersion\": 1}").status());
    }

    private static Migration migration(int from, java.util.function.UnaryOperator<JsonObject> body) {
        return new Migration() {
            @Override
            public int fromVersion() {
                return from;
            }

            @Override
            public JsonObject apply(JsonObject document) {
                return body.apply(document);
            }
        };
    }
}
