package io.github.bpickering2108.remindme.core.reminder;

import static io.github.bpickering2108.remindme.core.reminder.Snapshots.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.Reporter;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.storage.WorldStore;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReminderEngineTest {

    private static final Instant T0 = Instant.parse("2026-11-28T12:00:00Z");
    private static final PlayerSnapshot EMPTY = player().build();
    private static final PlayerSnapshot RICH = player().item("minecraft:diamond", 3).build();
    private static final PlayerSnapshot NETHER = player().dimension("minecraft:the_nether").build();

    @TempDir
    Path dir;

    private static Reminder pickaxe() {
        return new Reminder("pickaxe", "Craft a diamond pickaxe",
                List.of(new Condition.Inventory("minecraft:diamond", 3)), FiringPolicy.ONE_SHOT, true);
    }

    private static Reminder nether(long cooldownSeconds) {
        return new Reminder("nether", "Bring flint and steel",
                List.of(new Condition.Dimension("minecraft:the_nether")),
                FiringPolicy.repeating(cooldownSeconds), true);
    }

    private static WorldData with(Reminder... reminders) {
        return WorldData.empty().withReminders(List.of(reminders));
    }

    private static ReminderState state(WorldData data, String id) {
        return data.firedState().getOrDefault(id, ReminderState.INITIAL);
    }

    /** Runs one check and returns the new data, asserting how many reminders fired. */
    private static WorldData check(WorldData data, PlayerSnapshot player, Instant now, int expectedFired) {
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data, player, now);
        assertEquals(expectedFired, result.fired().size(), "reminders fired at " + now);
        return result.data();
    }

    @Test
    void diamondPickaxeExample() {
        WorldData data = with(pickaxe());
        data = check(data, EMPTY, T0, 0);
        data = check(data, player().item("minecraft:diamond", 2).build(), T0.plusSeconds(1), 0);
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data, RICH, T0.plusSeconds(2));
        assertEquals(List.of(pickaxe()), result.fired());
        ReminderState fired = state(result.data(), "pickaxe");
        assertEquals(T0.plusSeconds(2), fired.lastFiredAt());
        assertTrue(fired.lastMet());
        assertTrue(fired.unseen());
    }

    @Test
    void firesOnTheTransitionNotWhileStillMet() {
        WorldData data = with(nether(0));
        data = check(data, NETHER, T0, 1);
        data = check(data, NETHER, T0.plusSeconds(1), 0);
        data = check(data, NETHER, T0.plusSeconds(100), 0);
        data = check(data, EMPTY, T0.plusSeconds(101), 0);
        check(data, NETHER, T0.plusSeconds(102), 1);
    }

    @Test
    void oneShotFiresOnlyOnce() {
        WorldData data = with(pickaxe());
        data = check(data, RICH, T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(10), 0);
        data = check(data, RICH, T0.plusSeconds(20), 0);
        assertEquals(T0, state(data, "pickaxe").lastFiredAt());
    }

    @Test
    void repeatingSkipsTransitionsDuringTheCooldown() {
        WorldData data = with(nether(600));
        data = check(data, NETHER, T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(60), 0);
        data = check(data, NETHER, T0.plusSeconds(120), 0);
        // Still in the Nether when the cooldown ends: the skipped transition does not come back.
        data = check(data, NETHER, T0.plusSeconds(700), 0);
        data = check(data, EMPTY, T0.plusSeconds(710), 0);
        data = check(data, NETHER, T0.plusSeconds(720), 1);
        assertEquals(T0.plusSeconds(720), state(data, "nether").lastFiredAt());
    }

    @Test
    void repeatingFiresExactlyAtTheEndOfTheCooldown() {
        WorldData data = with(nether(60));
        data = check(data, NETHER, T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(30), 0);
        check(data, NETHER, T0.plusSeconds(60), 1);
    }

    @Test
    void clockGoingBackDoesNotBlockARepeatingReminder() {
        WorldData data = with(nether(600));
        data = check(data, NETHER, T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(1), 0);
        check(data, NETHER, T0.minusSeconds(3600), 1);
    }

    @Test
    void onLoginOneShotFiresOnTheNextLoginOnly() {
        Reminder reminder = new Reminder("login", "Check the farm", List.of(new Condition.OnLogin()),
                FiringPolicy.ONE_SHOT, true);
        WorldData data = with(reminder);
        data = check(data, player().login().build(), T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(1), 0);
        check(data, player().login().build(), T0.plusSeconds(3600), 0);
    }

    @Test
    void onLoginRepeatingFiresOnEveryLogin() {
        Reminder reminder = new Reminder("login", "Check the farm", List.of(new Condition.OnLogin()),
                FiringPolicy.repeating(0), true);
        WorldData data = with(reminder);
        data = check(data, player().login().build(), T0, 1);
        data = check(data, EMPTY, T0.plusSeconds(1), 0);
        data = check(data, player().login().build(), T0.plusSeconds(3600), 1);
        assertFalse(state(check(data, EMPTY, T0.plusSeconds(3601), 0), "login").lastMet());
    }

    @Test
    void onLoginCombinesWithOtherConditions() {
        Reminder reminder = new Reminder("login", "Back in the Nether", List.of(new Condition.OnLogin(),
                new Condition.Dimension("minecraft:the_nether")), FiringPolicy.repeating(0), true);
        WorldData data = with(reminder);
        data = check(data, player().login().build(), T0, 0);
        check(data, player().login().dimension("minecraft:the_nether").build(), T0.plusSeconds(60), 1);
    }

    @Test
    void disabledRemindersAreSkippedAndKeepTheirState() {
        Reminder disabled = new Reminder("pickaxe", "x", pickaxe().conditions(), FiringPolicy.ONE_SHOT, false);
        WorldData data = with(disabled);
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data, RICH, T0);
        assertTrue(result.fired().isEmpty());
        assertSame(data, result.data());
    }

    @Test
    void reminderWithoutConditionsOrWithUnknownOnesNeverFires() {
        Reminder empty = new Reminder("empty", "x", List.of(), FiringPolicy.repeating(0), true);
        Reminder unknown = new Reminder("unknown", "y", List.of(new Condition.Unknown("future", "{}")),
                FiringPolicy.repeating(0), true);
        WorldData data = with(empty, unknown);
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data, player().login().build(), T0);
        assertTrue(result.fired().isEmpty());
        assertSame(data, result.data());
    }

    @Test
    void unchangedCheckReturnsTheSameData() {
        WorldData data = with(pickaxe(), nether(0));
        assertSame(data, ReminderEngine.evaluate(data, EMPTY, T0).data());
        WorldData fired = check(data, RICH, T0, 1);
        assertSame(fired, ReminderEngine.evaluate(fired, RICH, T0.plusSeconds(1)).data());
    }

    @Test
    void severalRemindersFireInListOrder() {
        Reminder level = new Reminder("level", "Enchant", List.of(new Condition.XpLevel(30)), FiringPolicy.ONE_SHOT,
                true);
        WorldData data = with(level, pickaxe());
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data,
                player().xp(30).item("minecraft:diamond", 3).build(), T0);
        assertEquals(List.of("level", "pickaxe"), result.fired().stream().map(Reminder::id).toList());
    }

    @Test
    void markSeenClearsOnlyTheGivenUnseenFlags() {
        Reminder level = new Reminder("level", "Enchant", List.of(new Condition.XpLevel(30)), FiringPolicy.ONE_SHOT,
                true);
        WorldData data = check(with(level, pickaxe()), player().xp(30).item("minecraft:diamond", 3).build(), T0, 2);
        assertEquals(2, ReminderEngine.unseen(data).size());
        WorldData seen = ReminderEngine.markSeen(data, List.of("pickaxe", "missing"));
        assertEquals(List.of(level), ReminderEngine.unseen(seen));
        assertEquals(T0, state(seen, "pickaxe").lastFiredAt());
        assertTrue(state(seen, "pickaxe").lastMet());
        assertSame(seen, ReminderEngine.markSeen(seen, List.of("pickaxe")));
    }

    @Test
    void firingAgainMarksUnseenAgain() {
        WorldData data = with(nether(0));
        data = check(data, NETHER, T0, 1);
        data = ReminderEngine.markSeen(data, List.of("nether"));
        data = check(data, EMPTY, T0.plusSeconds(1), 0);
        assertFalse(state(data, "nether").unseen());
        data = check(data, NETHER, T0.plusSeconds(2), 1);
        assertTrue(state(data, "nether").unseen());
    }

    @Test
    void referencedTagsListsTagsOfEnabledRemindersOnly() {
        Reminder gems = new Reminder("gems", "x", List.of(new Condition.Inventory("#c:gems/diamond", 3),
                new Condition.Inventory("minecraft:stick", 2), new Condition.Inventory("#", 1)),
                FiringPolicy.ONE_SHOT, true);
        Reminder off = new Reminder("off", "y", List.of(new Condition.Inventory("#minecraft:logs", 1)),
                FiringPolicy.ONE_SHOT, false);
        WorldData data = with(gems, off);
        assertEquals(Set.of("c:gems/diamond"), ReminderEngine.referencedTags(data));
        assertTrue(ReminderEngine.hasEnabledReminders(data));
        assertFalse(ReminderEngine.hasEnabledReminders(with(off)));
    }

    @Test
    void firedStateSurvivesSavingAndRejoining() {
        WorldData data = check(with(pickaxe(), nether(600)), player().item("minecraft:diamond", 3)
                .dimension("minecraft:the_nether").build(), T0, 2);
        data = ReminderEngine.markSeen(data, List.of("nether"));

        WorldData reloaded;
        try (WorldStore store = new WorldStore(dir, Reporter.NONE)) {
            store.load("sp-test");
            store.requestSave("sp-test", data);
            store.flush();
            reloaded = store.load("sp-test").data();
        }
        assertEquals(data.firedState(), reloaded.firedState());

        // Rejoining while still holding the diamonds and in the Nether fires nothing.
        PlayerSnapshot rejoin = player().login().item("minecraft:diamond", 3).dimension("minecraft:the_nether")
                .build();
        check(reloaded, rejoin, T0.plusSeconds(3600), 0);
        // Leaving and re-entering the Nether after the cooldown fires the repeating one again.
        WorldData left = check(reloaded, EMPTY, T0.plusSeconds(3601), 0);
        check(left, NETHER, T0.plusSeconds(3602), 1);
    }

    @Test
    void stateForDeletedRemindersIsDroppedOnLoad() {
        WorldData data = check(with(pickaxe()), RICH, T0, 1).withReminders(List.of());
        assertEquals(Map.of(), data.normalised().firedState());
    }

    @Test
    void shorthandTagsAreCountedUnderTheirFullId() {
        Reminder logs = new Reminder("logs", "x", List.of(new Condition.Inventory("#logs", 1)), FiringPolicy.ONE_SHOT,
                true);
        assertEquals(Set.of("minecraft:logs"), ReminderEngine.referencedTags(with(logs)));
    }
}
