package io.github.bpickering2108.remindme.core.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.LoginScreenMode;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LoginCardsTest {

    private static final Instant T = Instant.parse("2026-11-28T10:00:00Z");

    private static Note note(String id, String text, boolean pinned, int order) {
        return new Note(id, text, pinned, order, T, T);
    }

    private static List<Card.Kind> kinds(List<Card> cards) {
        return cards.stream().map(Card::kind).toList();
    }

    @Test
    void emptyWorldHasNoCards() {
        assertTrue(LoginCards.build(WorldData.empty(), false).isEmpty());
    }

    @Test
    void cardsComeInDisplayOrder() {
        WorldData data = WorldData.empty().withGoal("Finish the castle").withNotes(List.of(
                note("a", "plain one", false, 0),
                note("b", "pinned second", true, 2),
                note("c", "pinned first", true, 1),
                note("d", "plain two", false, 3)));
        List<Card> cards = LoginCards.build(data, true);

        assertEquals(List.of(Card.Kind.TUTORIAL, Card.Kind.GOAL, Card.Kind.PINNED_NOTE, Card.Kind.PINNED_NOTE,
                Card.Kind.OTHER_NOTES), kinds(cards));
        assertEquals("Finish the castle", cards.get(1).text());
        assertEquals("pinned first", cards.get(2).text());
        assertEquals("pinned second", cards.get(3).text());
        assertEquals(List.of("plain one", "plain two"), cards.get(4).items());
        assertTrue(cards.get(4).collapsible());
        assertFalse(cards.get(2).collapsible());
    }

    @Test
    void blankGoalGivesNoGoalCard() {
        WorldData data = WorldData.empty().withGoal("   ");
        assertTrue(LoginCards.build(data, false).isEmpty());
    }

    @Test
    void onlyUnpinnedNotesGiveOneCollapsedCard() {
        WorldData data = WorldData.empty().withNotes(List.of(note("a", "x", false, 0), note("b", "y", false, 1)));
        List<Card> cards = LoginCards.build(data, false);
        assertEquals(List.of(Card.Kind.OTHER_NOTES), kinds(cards));
    }

    @Test
    void ifContentShowsForGoalPinnedOrTutorialOnly() {
        WorldData unpinnedOnly = WorldData.empty().withNotes(List.of(note("a", "x", false, 0)));
        assertFalse(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT, LoginCards.build(WorldData.empty(), false)));
        assertFalse(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT, LoginCards.build(unpinnedOnly, false)));
        assertTrue(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT, LoginCards.build(WorldData.empty(), true)));
        assertTrue(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT,
                LoginCards.build(WorldData.empty().withGoal("goal"), false)));
        assertTrue(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT,
                LoginCards.build(WorldData.empty().withNotes(List.of(note("a", "x", true, 0))), false)));
    }

    @Test
    void alwaysAndNeverIgnoreContent() {
        List<Card> none = List.of();
        List<Card> some = LoginCards.build(WorldData.empty().withGoal("goal"), true);
        assertTrue(LoginCards.shouldShow(LoginScreenMode.ALWAYS, none));
        assertFalse(LoginCards.shouldShow(LoginScreenMode.NEVER, some));
        assertTrue(LoginCards.shouldShow(null, some));
    }

    @Test
    void cardCopiesItemsAndFillsNulls() {
        Card card = new Card(Card.Kind.GOAL, null, null);
        assertEquals("", card.text());
        assertEquals(List.of(), card.items());
    }

    @Test
    void unseenFiredRemindersComeAfterTheTutorialAndOpenTheScreen() {
        List<Condition> login = List.of(new Condition.OnLogin());
        WorldData data = WorldData.empty().withGoal("goal").withReminders(List.of(
                new Reminder("seen", "Already seen", login, FiringPolicy.ONE_SHOT, true),
                new Reminder("fired", "Check the farm", login, FiringPolicy.ONE_SHOT, true),
                new Reminder("idle", "Never fired", login, FiringPolicy.ONE_SHOT, true)))
                .withFiredState(Map.of(
                        "seen", new ReminderState(T, true, false),
                        "fired", new ReminderState(T, true, true)));
        List<Card> cards = LoginCards.build(data, true);
        assertEquals(List.of(Card.Kind.TUTORIAL, Card.Kind.FIRED_REMINDER, Card.Kind.GOAL), kinds(cards));
        assertEquals("Check the farm", cards.get(1).text());
        assertTrue(LoginCards.shouldShow(LoginScreenMode.IF_CONTENT, LoginCards.build(data.withGoal(""), false)));
    }
}
