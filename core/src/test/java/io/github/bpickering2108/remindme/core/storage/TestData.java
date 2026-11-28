package io.github.bpickering2108.remindme.core.storage;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Sample data shared by the storage tests. */
final class TestData {

    static final Instant CREATED = Instant.parse("2026-11-28T10:15:30Z");
    static final Instant UPDATED = Instant.parse("2026-11-28T11:00:00Z");

    private TestData() {
    }

    /** A world with every field and every condition type filled in. */
    static WorldData full() {
        Note pinned = new Note("note-1", "Build the <reactor>\nthen the \"farm\"", true, 0, CREATED, UPDATED);
        Note plain = new Note("note-2", "café → mine", false, 1, CREATED, CREATED);
        Reminder pickaxe = new Reminder("rem-1", "Craft a diamond pickaxe",
                List.of(new Condition.Inventory("minecraft:diamond", 3)), FiringPolicy.ONE_SHOT, true);
        Reminder everything = new Reminder("rem-2", "Everything", List.of(
                new Condition.Inventory("#c:gems/diamond", 1),
                new Condition.Dimension("minecraft:the_nether"),
                new Condition.Biome("somemod:glowing_forest"),
                new Condition.XpLevel(30),
                new Condition.Proximity("minecraft:overworld", -120, 64, 3500, 16),
                new Condition.OnLogin()),
                FiringPolicy.repeating(600), false);
        Map<String, ReminderState> state = Map.of(
                "rem-1", new ReminderState(UPDATED, true, true),
                "rem-2", ReminderState.INITIAL);
        return new WorldData(WorldData.CURRENT_SCHEMA_VERSION, "Finish the castle",
                List.of(pinned, plain), List.of(pickaxe, everything), state);
    }

    static WorldData withGoal(String goal) {
        return WorldData.empty().withGoal(goal);
    }
}
