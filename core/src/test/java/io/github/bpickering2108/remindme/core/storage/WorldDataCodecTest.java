package io.github.bpickering2108.remindme.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WorldDataCodecTest {

    private final WorldDataCodec codec = new WorldDataCodec();

    @Test
    void roundTripPreservesEverything() {
        WorldData original = TestData.full();

        WorldDataCodec.Decoded decoded = codec.decode(codec.encode(original));

        assertEquals(WorldDataCodec.Status.OK, decoded.status());
        assertEquals(original, decoded.data());
    }

    @Test
    void encodedJsonIsHumanReadable() {
        String json = codec.encode(TestData.full());

        assertTrue(json.startsWith("{\n  \"schemaVersion\": 1,"), json);
        assertTrue(json.contains("\"goal\": \"Finish the castle\""));
        assertTrue(json.contains("\"createdAt\": \"2026-11-28T10:15:30Z\""));
        assertTrue(json.contains("\"type\": \"inventory\""));
        assertTrue(json.contains("\"item\": \"minecraft:diamond\""));
        assertTrue(json.contains("\"mode\": \"repeating\""));
        assertTrue(json.contains("Build the <reactor>"), "no HTML escaping");
    }

    @Test
    void unknownFieldsAreIgnored() {
        String json = """
                {"schemaVersion": 1, "goal": "g", "futureField": {"a": 1},
                 "notes": [{"id": "n", "text": "t", "colour": "red"}]}
                """;

        WorldDataCodec.Decoded decoded = codec.decode(json);

        assertEquals(WorldDataCodec.Status.OK, decoded.status());
        assertEquals("g", decoded.data().goal());
        assertEquals("t", decoded.data().notes().get(0).text());
    }

    @Test
    void missingFieldsGetDefaults() {
        WorldDataCodec.Decoded decoded = codec.decode("{\"schemaVersion\": 1, \"notes\": [{}], \"reminders\": [{}]}");

        WorldData data = decoded.data();
        assertEquals(WorldDataCodec.Status.OK, decoded.status());
        assertEquals("", data.goal());
        assertFalse(data.notes().get(0).id().isBlank());
        assertEquals(Instant.EPOCH, data.notes().get(0).createdAt());
        assertEquals(FiringPolicy.ONE_SHOT, data.reminders().get(0).policy());
    }

    @Test
    void missingSchemaVersionIsReadAsVersionOne() {
        WorldDataCodec.Decoded decoded = codec.decode("{\"goal\": \"hand written\"}");

        assertEquals(WorldDataCodec.Status.OK, decoded.status());
        assertEquals("hand written", decoded.data().goal());
    }

    @Test
    void timestampsAcceptEpochMillisAndToleratesGarbage() {
        String json = """
                {"notes": [{"id": "a", "createdAt": 0, "updatedAt": "not a date"}]}
                """;

        var note = codec.decode(json).data().notes().get(0);

        assertEquals(Instant.EPOCH, note.createdAt());
        assertEquals(Instant.EPOCH, note.updatedAt());
    }

    @Test
    void unknownConditionTypeIsKeptAndWrittenBackUnchanged() {
        String json = """
                {"reminders": [{"id": "r", "conditions": [
                  {"type": "timeOfDay", "from": 13000, "to": 23000}]}]}
                """;

        WorldData data = codec.decode(json).data();
        Condition condition = data.reminders().get(0).conditions().get(0);
        String rewritten = codec.encode(data);

        Condition.Unknown unknown = assertInstanceOf(Condition.Unknown.class, condition);
        assertEquals("timeOfDay", unknown.type());
        assertTrue(rewritten.contains("\"type\": \"timeOfDay\""));
        assertTrue(rewritten.contains("\"from\": 13000"));
        assertEquals(data, codec.decode(rewritten).data());
    }

    @Test
    void malformedConditionBecomesUnknownWithoutLosingTheFile() {
        String json = """
                {"goal": "kept", "reminders": [{"id": "r", "conditions": [
                  {"type": "xpLevel", "level": "lots"}, "not an object",
                  {"type": "dimension", "dimension": "minecraft:the_end"}]}]}
                """;

        WorldDataCodec.Decoded decoded = codec.decode(json);
        List<Condition> conditions = decoded.data().reminders().get(0).conditions();

        assertEquals(WorldDataCodec.Status.OK, decoded.status());
        assertEquals("kept", decoded.data().goal());
        assertInstanceOf(Condition.Unknown.class, conditions.get(0));
        assertInstanceOf(Condition.Unknown.class, conditions.get(1));
        assertEquals(new Condition.Dimension("minecraft:the_end"), conditions.get(2));
    }

    @Test
    void unknownIdsAreData() {
        String json = """
                {"reminders": [{"id": "r", "conditions": [
                  {"type": "inventory", "item": "removedmod:gadget", "minCount": 2}]}]}
                """;

        Condition condition = codec.decode(json).data().reminders().get(0).conditions().get(0);

        assertEquals(new Condition.Inventory("removedmod:gadget", 2), condition);
    }

    @Test
    void unknownFiringModeFallsBackToOneShot() {
        String json = "{\"reminders\": [{\"id\": \"r\", \"policy\": {\"mode\": \"sometimes\", \"cooldownSeconds\": 5}}]}";

        assertEquals(FiringPolicy.ONE_SHOT, codec.decode(json).data().reminders().get(0).policy());
    }

    @Test
    void newerSchemaVersionIsReportedNotRead() {
        WorldDataCodec.Decoded decoded = codec.decode("{\"schemaVersion\": 99, \"goal\": \"from the future\"}");

        assertEquals(WorldDataCodec.Status.FUTURE_VERSION, decoded.status());
        assertEquals(99, decoded.fileVersion());
        assertEquals(WorldData.empty(), decoded.data());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "not json at all {",
        "[1, 2, 3]",
        "\"just a string\"",
        "{\"schemaVersion\": \"one\"}",
        "{\"schemaVersion\": 0}",
        "{\"schemaVersion\": -3}",
        "{\"notes\": \"should be a list\"}",
        "{\"notes\": [{\"text\": {\"nested\": true}}]}",
        "{\"goal\": \"truncated",
    })
    void corruptInputIsReportedAndNeverThrows(String text) {
        WorldDataCodec.Decoded decoded = codec.decode(text);

        assertEquals(WorldDataCodec.Status.CORRUPT, decoded.status(), text);
        assertEquals(WorldData.empty(), decoded.data());
    }
}
