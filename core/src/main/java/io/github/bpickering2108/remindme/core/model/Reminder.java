package io.github.bpickering2108.remindme.core.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A message shown when all of its conditions hold.
 *
 * @param id         stable unique ID (a random UUID string)
 * @param message    the text shown to the player
 * @param conditions conditions combined with AND; an empty list never fires
 * @param policy     how often it may fire
 * @param enabled    disabled reminders are kept but never evaluated
 */
public record Reminder(String id, String message, List<Condition> conditions, FiringPolicy policy, boolean enabled) {

    public Reminder {
        conditions = conditions == null ? List.of() : conditions.stream().filter(Objects::nonNull).toList();
    }

    /** Creates a new enabled one-shot reminder with a fresh ID. */
    public static Reminder create(String message, List<Condition> conditions) {
        return new Reminder(UUID.randomUUID().toString(), message, conditions, FiringPolicy.ONE_SHOT, true);
    }

    Reminder normalised() {
        FiringPolicy safePolicy = policy == null ? FiringPolicy.ONE_SHOT : policy.normalised();
        return new Reminder(Normalise.id(id), Normalise.text(message), conditions, safePolicy, enabled);
    }

    Reminder withId(String newId) {
        return new Reminder(newId, message, conditions, policy, enabled);
    }
}
