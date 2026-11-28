package io.github.bpickering2108.remindme.core.model;

import java.time.Instant;

/**
 * Persisted firing state of one reminder, so behaviour survives leaving and rejoining.
 *
 * @param lastFiredAt when it last fired, or null if never
 * @param lastMet     whether its conditions held at the last check (used for edge detection)
 * @param unseen      fired while the player could not see it; shown on the next login screen
 */
public record ReminderState(Instant lastFiredAt, boolean lastMet, boolean unseen) {

    /** State of a reminder that has never been checked. */
    public static final ReminderState INITIAL = new ReminderState(null, false, false);
}
