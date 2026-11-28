package io.github.bpickering2108.remindme.core.reminder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RemindersTest {

    private static final Instant T = Instant.parse("2026-11-28T12:00:00Z");
    private static final List<Condition> DIAMONDS = List.of(new Condition.Inventory("minecraft:diamond", 3));
    private static final List<Condition> NETHER = List.of(new Condition.Dimension("minecraft:the_nether"));

    /** A world with one fired, seen, one-shot reminder "r" whose conditions still hold. */
    private static WorldData fired() {
        return WorldData.empty()
                .withReminders(List.of(new Reminder("r", "Craft a pickaxe", DIAMONDS, FiringPolicy.ONE_SHOT, true)))
                .withFiredState(Map.of("r", new ReminderState(T, true, false)));
    }

    @Test
    void addCreatesAnEnabledOneShotReminder() {
        WorldData data = Reminders.add(WorldData.empty(), "  Craft a pickaxe  ", DIAMONDS);
        assertEquals(1, data.reminders().size());
        Reminder reminder = data.reminders().get(0);
        assertEquals("Craft a pickaxe", reminder.message());
        assertEquals(DIAMONDS, reminder.conditions());
        assertEquals(FiringPolicy.ONE_SHOT, reminder.policy());
        assertTrue(reminder.enabled());
        assertFalse(reminder.id().isBlank());
        assertSame(reminder, Reminders.find(data, reminder.id()));
    }

    @Test
    void invalidRemindersAreNotSaved() {
        WorldData empty = WorldData.empty();
        assertSame(empty, Reminders.add(empty, "   ", DIAMONDS));
        assertSame(empty, Reminders.add(empty, null, DIAMONDS));
        assertSame(empty, Reminders.add(empty, "x", List.of()));
        assertSame(empty, Reminders.add(empty, "x", null));
        assertSame(empty, Reminders.add(empty, "x", Collections.nCopies(Reminders.MAX_CONDITIONS + 1,
                new Condition.OnLogin())));
        List<Condition> withNull = new ArrayList<>();
        withNull.add(null);
        assertSame(empty, Reminders.add(empty, "x", withNull));
    }

    @Test
    void messageIsOneShortLine() {
        assertEquals("first second", Reminders.cleanMessage("first\nsecond"));
        assertEquals("a b", Reminders.cleanMessage("a\r\nb"));
        assertEquals(Reminders.MAX_MESSAGE_LENGTH, Reminders.cleanMessage("x".repeat(1000)).length());
        String emoji = "😀";
        String cut = Reminders.cleanMessage("x".repeat(Reminders.MAX_MESSAGE_LENGTH - 1) + emoji);
        assertFalse(Character.isHighSurrogate(cut.charAt(cut.length() - 1)));
    }

    @Test
    void savingOnlyTheMessageKeepsFiringState() {
        WorldData data = Reminders.save(fired(), "r", "Craft two pickaxes", DIAMONDS, FiringPolicy.ONE_SHOT, true);
        assertEquals("Craft two pickaxes", Reminders.find(data, "r").message());
        assertEquals(fired().firedState(), data.firedState());
    }

    @Test
    void changingConditionsOrPolicyRearms() {
        WorldData newConditions = Reminders.save(fired(), "r", "Craft a pickaxe", NETHER, FiringPolicy.ONE_SHOT, true);
        assertEquals(Map.of(), newConditions.firedState());
        WorldData newPolicy = Reminders.save(fired(), "r", "Craft a pickaxe", DIAMONDS, FiringPolicy.repeating(60),
                true);
        assertEquals(Map.of(), newPolicy.firedState());
        assertEquals(FiringPolicy.repeating(60), Reminders.find(newPolicy, "r").policy());
    }

    @Test
    void saveKeepsPositionAndAddsUnknownIdsAtTheEnd() {
        WorldData data = Reminders.add(fired(), "second", NETHER);
        data = Reminders.save(data, "r", "renamed", DIAMONDS, FiringPolicy.ONE_SHOT, true);
        assertEquals("renamed", data.reminders().get(0).message());
        data = Reminders.save(data, "new-id", "third", NETHER, FiringPolicy.ONE_SHOT, false);
        assertEquals("new-id", data.reminders().get(2).id());
        assertFalse(data.reminders().get(2).enabled());
    }

    @Test
    void cooldownIsLimited() {
        WorldData data = Reminders.save(WorldData.empty(), "r", "x", NETHER, FiringPolicy.repeating(Long.MAX_VALUE),
                true);
        assertEquals(Reminders.MAX_COOLDOWN_SECONDS, Reminders.find(data, "r").policy().cooldownSeconds());
    }

    @Test
    void deleteRemovesTheReminderAndItsState() {
        WorldData data = Reminders.delete(fired(), "r");
        assertTrue(data.reminders().isEmpty());
        assertTrue(data.firedState().isEmpty());
        assertSame(data, Reminders.delete(data, "r"));
    }

    @Test
    void disablingKeepsStateAndEnablingForgetsLastMet() {
        WorldData off = Reminders.setEnabled(fired(), "r", false);
        assertFalse(Reminders.find(off, "r").enabled());
        assertEquals(fired().firedState(), off.firedState());
        assertSame(off, Reminders.setEnabled(off, "r", false));

        WorldData on = Reminders.setEnabled(off, "r", true);
        assertTrue(Reminders.find(on, "r").enabled());
        assertEquals(new ReminderState(T, false, false), on.firedState().get("r"));
        assertSame(on, Reminders.setEnabled(on, "missing", false));
    }

    @Test
    void reEnabledRepeatingReminderFiresIfItsConditionsHold() {
        WorldData data = Reminders.save(WorldData.empty(), "r", "x", DIAMONDS, FiringPolicy.repeating(0), true);
        PlayerSnapshot rich = Snapshots.player().item("minecraft:diamond", 3).build();
        data = ReminderEngine.evaluate(data, rich, T).data();
        data = Reminders.setEnabled(Reminders.setEnabled(data, "r", false), "r", true);
        assertEquals(1, ReminderEngine.evaluate(data, rich, T.plusSeconds(1)).fired().size());
    }

    @Test
    void rearmClearsStateSoASpentReminderCanFireAgain() {
        Reminder reminder = Reminders.find(fired(), "r");
        assertTrue(Reminders.isSpent(fired(), reminder));
        assertTrue(Reminders.canRearm(fired(), "r"));
        WorldData rearmed = Reminders.rearm(fired(), "r");
        assertFalse(Reminders.isSpent(rearmed, reminder));
        assertFalse(Reminders.canRearm(rearmed, "r"));
        assertSame(rearmed, Reminders.rearm(rearmed, "r"));
        PlayerSnapshot rich = Snapshots.player().item("minecraft:diamond", 3).build();
        assertEquals(1, ReminderEngine.evaluate(rearmed, rich, T.plusSeconds(1)).fired().size());
    }

    @Test
    void repeatingRemindersAreNeverSpent() {
        WorldData data = Reminders.save(fired(), "r", "x", DIAMONDS, FiringPolicy.repeating(0), true)
                .withFiredState(Map.of("r", new ReminderState(T, true, false)));
        assertFalse(Reminders.isSpent(data, Reminders.find(data, "r")));
    }

    @Test
    void findReturnsNullForUnknownIds() {
        assertNull(Reminders.find(WorldData.empty(), "nope"));
        assertNotNull(Reminders.find(fired(), "r"));
    }

    @Test
    void numbersAreClamped() {
        assertEquals(0, Reminders.clampNumber(-5));
        assertEquals(Reminders.MAX_NUMBER, Reminders.clampNumber(Long.MAX_VALUE));
        assertEquals(42, Reminders.clampNumber(42));
    }
}
