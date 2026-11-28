package io.github.bpickering2108.remindme.core.notebook;

import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The notebook operations the player can perform: add, edit, delete, pin, reorder notes and set
 * the current goal. Every method is a pure function that returns new {@link WorldData}; when an
 * operation does not apply (unknown ID, blank text, already at the top) the input is returned
 * unchanged, so callers can compare with {@code equals} to see whether anything changed.
 *
 * <p>After any change the notes are kept in display order with {@code order} renumbered
 * {@code 0, 1, 2, ...}.
 */
public final class Notebook {

    /** Longest note text kept, in UTF-16 characters. Longer text is cut. */
    public static final int MAX_NOTE_LENGTH = 4000;

    /** Longest goal kept, in UTF-16 characters. */
    public static final int MAX_GOAL_LENGTH = 200;

    private static final Comparator<Note> DISPLAY_ORDER = Comparator
            .comparingInt(Note::order)
            .thenComparing(Note::createdAt)
            .thenComparing(Note::id);

    private Notebook() {
    }

    /** The notes in the order the player arranged them. */
    public static List<Note> ordered(WorldData data) {
        return data.notes().stream().sorted(DISPLAY_ORDER).toList();
    }

    /** Finds a note by ID, or returns null. */
    public static Note find(WorldData data, String id) {
        for (Note note : data.notes()) {
            if (note.id().equals(id)) {
                return note;
            }
        }
        return null;
    }

    /** Adds a note at the end of the list. Blank text adds nothing. */
    public static WorldData add(WorldData data, String text, Instant now) {
        String clean = cleanNote(text);
        if (clean.isEmpty()) {
            return data;
        }
        List<Note> notes = new ArrayList<>(ordered(data));
        notes.add(Note.create(clean, notes.size(), now));
        return data.withNotes(renumber(notes));
    }

    /** Replaces a note's text. Blank text or unchanged text changes nothing. */
    public static WorldData edit(WorldData data, String id, String text, Instant now) {
        String clean = cleanNote(text);
        Note old = find(data, id);
        if (old == null || clean.isEmpty() || clean.equals(old.text())) {
            return data;
        }
        Note updated = new Note(old.id(), clean, old.pinned(), old.order(), old.createdAt(), now);
        return replace(data, updated);
    }

    /** Removes a note. */
    public static WorldData delete(WorldData data, String id) {
        if (find(data, id) == null) {
            return data;
        }
        List<Note> notes = new ArrayList<>(ordered(data));
        notes.removeIf(note -> note.id().equals(id));
        return data.withNotes(renumber(notes));
    }

    /** Pins or unpins a note. Pinning is not an edit, so {@code updatedAt} is kept. */
    public static WorldData setPinned(WorldData data, String id, boolean pinned) {
        Note old = find(data, id);
        if (old == null || old.pinned() == pinned) {
            return data;
        }
        return replace(data, new Note(old.id(), old.text(), pinned, old.order(), old.createdAt(), old.updatedAt()));
    }

    /**
     * Moves a note up (negative offset) or down (positive offset) the list, stopping at either
     * end.
     */
    public static WorldData move(WorldData data, String id, int offset) {
        List<Note> notes = new ArrayList<>(ordered(data));
        int from = indexOf(notes, id);
        if (from < 0) {
            return data;
        }
        int to = Math.max(0, Math.min(notes.size() - 1, from + offset));
        if (to == from) {
            return data;
        }
        notes.add(to, notes.remove(from));
        return data.withNotes(renumber(notes));
    }

    /** Sets the current goal. It is a single line; blank text clears it. */
    public static WorldData setGoal(WorldData data, String text) {
        String clean = cleanGoal(text);
        return clean.equals(data.goal()) ? data : data.withGoal(clean);
    }

    /** Normalises note text: unified line breaks, no surrounding blank space, limited length. */
    public static String cleanNote(String text) {
        if (text == null) {
            return "";
        }
        String unified = text.replace("\r\n", "\n").replace('\r', '\n').strip();
        return cut(unified, MAX_NOTE_LENGTH).strip();
    }

    /** Normalises goal text: one line, no surrounding blank space, limited length. */
    public static String cleanGoal(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').strip();
        return cut(oneLine, MAX_GOAL_LENGTH).strip();
    }

    /** Cuts text to a maximum length without splitting a surrogate pair. */
    static String cut(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        int end = max;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }

    private static WorldData replace(WorldData data, Note updated) {
        List<Note> notes = new ArrayList<>(ordered(data));
        notes.set(indexOf(notes, updated.id()), updated);
        return data.withNotes(renumber(notes));
    }

    private static int indexOf(List<Note> notes, String id) {
        for (int i = 0; i < notes.size(); i++) {
            if (notes.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private static List<Note> renumber(List<Note> notes) {
        List<Note> result = new ArrayList<>(notes.size());
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            result.add(note.order() == i ? note
                    : new Note(note.id(), note.text(), note.pinned(), i, note.createdAt(), note.updatedAt()));
        }
        return result;
    }
}
