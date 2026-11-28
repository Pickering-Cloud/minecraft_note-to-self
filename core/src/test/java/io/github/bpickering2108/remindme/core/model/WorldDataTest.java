package io.github.bpickering2108.remindme.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorldDataTest {

    @Test
    void constructorReplacesNullCollectionsAndDropsNullEntries() {
        WorldData data = new WorldData(1, null, Arrays.asList(null, Note.create("a", 0, Instant.EPOCH)), null, null);

        assertEquals("", data.goal());
        assertEquals(1, data.notes().size());
        assertTrue(data.reminders().isEmpty());
        assertTrue(data.firedState().isEmpty());
    }

    @Test
    void normalisedFillsMissingNoteFields() {
        Note broken = new Note(null, null, true, 3, null, null);

        Note fixed = new WorldData(1, "", List.of(broken), List.of(), Map.of()).normalised().notes().get(0);

        assertNotNull(fixed.id());
        assertFalse(fixed.id().isBlank());
        assertEquals("", fixed.text());
        assertTrue(fixed.pinned());
        assertEquals(3, fixed.order());
        assertEquals(Instant.EPOCH, fixed.createdAt());
        assertEquals(Instant.EPOCH, fixed.updatedAt());
    }

    @Test
    void normalisedFillsMissingReminderFields() {
        Reminder broken = new Reminder("r1", null, null, null, true);

        Reminder fixed = new WorldData(1, "", List.of(), List.of(broken), Map.of()).normalised().reminders().get(0);

        assertEquals("", fixed.message());
        assertTrue(fixed.conditions().isEmpty());
        assertEquals(FiringPolicy.ONE_SHOT, fixed.policy());
    }

    @Test
    void normalisedReplacesDuplicateIds() {
        Note first = new Note("same", "first", false, 0, Instant.EPOCH, Instant.EPOCH);
        Note second = new Note("same", "second", false, 1, Instant.EPOCH, Instant.EPOCH);

        List<Note> notes = new WorldData(1, "", List.of(first, second), List.of(), Map.of()).normalised().notes();

        assertEquals("same", notes.get(0).id());
        assertNotEquals("same", notes.get(1).id());
        assertEquals("second", notes.get(1).text());
    }

    @Test
    void normalisedDropsStateForDeletedReminders() {
        Reminder kept = new Reminder("kept", "m", List.of(new Condition.OnLogin()), FiringPolicy.ONE_SHOT, true);
        Map<String, ReminderState> state = new HashMap<>();
        state.put("kept", ReminderState.INITIAL);
        state.put("gone", ReminderState.INITIAL);

        WorldData data = new WorldData(1, "", List.of(), List.of(kept), state).normalised();

        assertEquals(Map.of("kept", ReminderState.INITIAL), data.firedState());
    }

    @Test
    void firingPolicyNormalisesUnknownModeAndNegativeCooldown() {
        Reminder noMode = new Reminder("a", "m", List.of(), new FiringPolicy(null, 60), true);
        Reminder negative = new Reminder("b", "m", List.of(), new FiringPolicy(FiringPolicy.Mode.REPEATING, -5), true);

        List<Reminder> fixed = new WorldData(1, "", List.of(), List.of(noMode, negative), Map.of())
                .normalised().reminders();

        assertEquals(FiringPolicy.ONE_SHOT, fixed.get(0).policy());
        assertEquals(FiringPolicy.repeating(0), fixed.get(1).policy());
    }

    @Test
    void inventoryConditionRecognisesTags() {
        assertTrue(new Condition.Inventory("#c:gems/diamond", 1).isTag());
        assertFalse(new Condition.Inventory("minecraft:diamond", 1).isTag());
        assertFalse(new Condition.Inventory(null, 1).isTag());
    }

    @Test
    void configValidatedClampsValuesAndFillsMode() {
        Config wild = new Config(null, false, 0, 10_000).validated();

        assertEquals(LoginScreenMode.IF_CONTENT, wild.loginScreen());
        assertEquals(false, wild.showTutorial());
        assertEquals(Config.MIN_TOAST_SECONDS, wild.toastDurationSeconds());
        assertEquals(Config.MAX_CHECK_TICKS, wild.checkIntervalTicks());
        assertEquals(Config.DEFAULT, Config.DEFAULT.validated());
    }
}
