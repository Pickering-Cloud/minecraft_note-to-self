package io.github.bpickering2108.remindme.core.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A player-written note. Plain text, may span several lines.
 *
 * @param id        stable unique ID (a random UUID string)
 * @param text      the note text, never null after normalisation
 * @param pinned    whether the note is shown on the login screen
 * @param order     sort position chosen by the player, lower first
 * @param createdAt when the note was created
 * @param updatedAt when the note was last edited
 */
public record Note(String id, String text, boolean pinned, int order, Instant createdAt, Instant updatedAt) {

    /** Creates a new unpinned note with a fresh ID. */
    public static Note create(String text, int order, Instant now) {
        return new Note(UUID.randomUUID().toString(), text, false, order, now, now);
    }

    /** Returns a copy with null fields replaced by safe defaults. */
    Note normalised() {
        return new Note(
                Normalise.id(id),
                Normalise.text(text),
                pinned,
                order,
                Normalise.time(createdAt),
                Normalise.time(updatedAt));
    }

    Note withId(String newId) {
        return new Note(newId, text, pinned, order, createdAt, updatedAt);
    }
}
