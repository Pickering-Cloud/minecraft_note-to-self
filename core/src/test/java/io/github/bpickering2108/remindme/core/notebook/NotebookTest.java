package io.github.bpickering2108.remindme.core.notebook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotebookTest {

    private static final Instant T1 = Instant.parse("2026-11-28T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-11-28T11:00:00Z");

    private static WorldData threeNotes() {
        WorldData data = WorldData.empty();
        data = Notebook.add(data, "first", T1);
        data = Notebook.add(data, "second", T1);
        return Notebook.add(data, "third", T1);
    }

    private static List<String> texts(WorldData data) {
        return Notebook.ordered(data).stream().map(Note::text).toList();
    }

    private static String idOf(WorldData data, String text) {
        return Notebook.ordered(data).stream().filter(n -> n.text().equals(text)).findFirst().orElseThrow().id();
    }

    @Test
    void addAppendsInOrderWithTimestamps() {
        WorldData data = threeNotes();
        assertEquals(List.of("first", "second", "third"), texts(data));
        assertEquals(List.of(0, 1, 2), Notebook.ordered(data).stream().map(Note::order).toList());
        Note note = Notebook.ordered(data).get(0);
        assertEquals(T1, note.createdAt());
        assertEquals(T1, note.updatedAt());
        assertFalse(note.pinned());
    }

    @Test
    void addIgnoresBlankText() {
        WorldData data = WorldData.empty();
        assertSame(data, Notebook.add(data, "   \n\t ", T1));
        assertSame(data, Notebook.add(data, null, T1));
    }

    @Test
    void addTrimsAndUnifiesLineBreaks() {
        WorldData data = Notebook.add(WorldData.empty(), "  line one\r\nline two\rline three  \n", T1);
        assertEquals("line one\nline two\nline three", Notebook.ordered(data).get(0).text());
    }

    @Test
    void addCutsVeryLongText() {
        String longText = "x".repeat(Notebook.MAX_NOTE_LENGTH + 500);
        WorldData data = Notebook.add(WorldData.empty(), longText, T1);
        assertEquals(Notebook.MAX_NOTE_LENGTH, Notebook.ordered(data).get(0).text().length());
    }

    @Test
    void cutNeverSplitsASurrogatePair() {
        String emojiAtLimit = "a".repeat(9) + "😀";
        assertEquals("a".repeat(9), Notebook.cut(emojiAtLimit, 10));
        assertEquals(emojiAtLimit, Notebook.cut(emojiAtLimit, 11));
    }

    @Test
    void editReplacesTextAndUpdatesTimestamp() {
        WorldData data = threeNotes();
        String id = idOf(data, "second");
        WorldData edited = Notebook.edit(data, id, "changed", T2);
        Note note = Notebook.find(edited, id);
        assertEquals("changed", note.text());
        assertEquals(T1, note.createdAt());
        assertEquals(T2, note.updatedAt());
        assertEquals(List.of("first", "changed", "third"), texts(edited));
    }

    @Test
    void editWithBlankUnchangedOrUnknownDoesNothing() {
        WorldData data = threeNotes();
        String id = idOf(data, "second");
        assertSame(data, Notebook.edit(data, id, "  ", T2));
        assertSame(data, Notebook.edit(data, id, "second", T2));
        assertSame(data, Notebook.edit(data, "no-such-id", "text", T2));
    }

    @Test
    void deleteRemovesAndRenumbers() {
        WorldData data = threeNotes();
        WorldData deleted = Notebook.delete(data, idOf(data, "first"));
        assertEquals(List.of("second", "third"), texts(deleted));
        assertEquals(List.of(0, 1), Notebook.ordered(deleted).stream().map(Note::order).toList());
        assertSame(deleted, Notebook.delete(deleted, "no-such-id"));
    }

    @Test
    void pinAndUnpinKeepTextAndTimestamp() {
        WorldData data = threeNotes();
        String id = idOf(data, "third");
        WorldData pinned = Notebook.setPinned(data, id, true);
        assertTrue(Notebook.find(pinned, id).pinned());
        assertEquals(T1, Notebook.find(pinned, id).updatedAt());
        assertEquals(texts(data), texts(pinned));
        assertSame(pinned, Notebook.setPinned(pinned, id, true));
        assertFalse(Notebook.find(Notebook.setPinned(pinned, id, false), id).pinned());
        assertSame(data, Notebook.setPinned(data, "no-such-id", true));
    }

    @Test
    void moveUpAndDown() {
        WorldData data = threeNotes();
        String third = idOf(data, "third");
        WorldData up = Notebook.move(data, third, -1);
        assertEquals(List.of("first", "third", "second"), texts(up));
        WorldData down = Notebook.move(up, idOf(up, "first"), 1);
        assertEquals(List.of("third", "first", "second"), texts(down));
        assertEquals(List.of(0, 1, 2), Notebook.ordered(down).stream().map(Note::order).toList());
    }

    @Test
    void moveStopsAtTheEnds() {
        WorldData data = threeNotes();
        assertSame(data, Notebook.move(data, idOf(data, "first"), -1));
        assertSame(data, Notebook.move(data, idOf(data, "third"), 1));
        assertEquals(List.of("second", "first", "third"), texts(Notebook.move(data, idOf(data, "second"), -10)));
        assertSame(data, Notebook.move(data, "no-such-id", 1));
    }

    @Test
    void orderedSortsHandEditedOrdersAndBreaksTies() {
        Note late = new Note("b", "late", false, 5, T2, T2);
        Note early = new Note("a", "early", false, 5, T1, T1);
        Note first = new Note("c", "first", false, -3, T2, T2);
        WorldData data = WorldData.empty().withNotes(List.of(late, early, first));
        assertEquals(List.of("first", "early", "late"), texts(data));
        // The next change renumbers them cleanly.
        WorldData added = Notebook.add(data, "new", T2);
        assertEquals(List.of(0, 1, 2, 3), Notebook.ordered(added).stream().map(Note::order).toList());
    }

    @Test
    void goalIsOneTrimmedLine() {
        WorldData data = Notebook.setGoal(WorldData.empty(), "  Build the\nreactor  ");
        assertEquals("Build the reactor", data.goal());
        assertSame(data, Notebook.setGoal(data, "Build the reactor"));
        assertEquals("", Notebook.setGoal(data, "   ").goal());
        assertEquals("", Notebook.setGoal(data, null).goal());
        String longGoal = "g".repeat(Notebook.MAX_GOAL_LENGTH + 1);
        assertEquals(Notebook.MAX_GOAL_LENGTH, Notebook.setGoal(data, longGoal).goal().length());
    }

    @Test
    void findReturnsNullForUnknownId() {
        assertNull(Notebook.find(threeNotes(), "no-such-id"));
    }
}
