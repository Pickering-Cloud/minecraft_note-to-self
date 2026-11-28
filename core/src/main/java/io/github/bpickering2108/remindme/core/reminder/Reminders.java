package io.github.bpickering2108.remindme.core.reminder;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Operations on a world's reminders, used by the reminder screens and {@code /remind}. Each
 * method returns new data; when nothing applies (unknown ID, invalid input) it returns the same
 * instance, so callers can tell that nothing changed.
 */
public final class Reminders {

    /** Longest reminder message, in characters. It is shown in a toast, so it stays short. */
    public static final int MAX_MESSAGE_LENGTH = 256;
    /** Most conditions in one reminder. */
    public static final int MAX_CONDITIONS = 8;
    /** Largest item count, level or radius the editor accepts. */
    public static final int MAX_NUMBER = 1_000_000;
    /** Longest cooldown, in seconds (one year). */
    public static final long MAX_COOLDOWN_SECONDS = 365L * 24 * 60 * 60;

    private Reminders() {
    }

    /** Finds a reminder by ID, or null. */
    public static Reminder find(WorldData data, String id) {
        for (Reminder reminder : data.reminders()) {
            if (reminder.id().equals(id)) {
                return reminder;
            }
        }
        return null;
    }

    /** The message as it will be saved: one line, trimmed, at most {@link #MAX_MESSAGE_LENGTH} characters. */
    public static String cleanMessage(String message) {
        if (message == null) {
            return "";
        }
        String oneLine = message.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').strip();
        return cut(oneLine, MAX_MESSAGE_LENGTH);
    }

    /** True if a reminder with this message and these conditions can be saved. */
    public static boolean isValid(String message, List<Condition> conditions) {
        return !cleanMessage(message).isEmpty() && conditions != null && !conditions.isEmpty()
                && conditions.size() <= MAX_CONDITIONS && conditions.stream().allMatch(Objects::nonNull);
    }

    /**
     * Saves a reminder: replaces the one with the same ID, or adds it at the end if there is
     * none. Changing the conditions or the firing policy re-arms it (its firing state is cleared),
     * because the old state described different conditions. Changing only the message or the
     * enabled flag keeps the state.
     *
     * @return the new data, or the same instance if the reminder is not valid
     */
    public static WorldData save(WorldData data, String id, String message, List<Condition> conditions,
            FiringPolicy policy, boolean enabled) {
        if (!isValid(message, conditions)) {
            return data;
        }
        String safeId = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        Reminder saved = new Reminder(safeId, cleanMessage(message), List.copyOf(conditions), clean(policy), enabled);
        List<Reminder> reminders = new ArrayList<>(data.reminders());
        Reminder existing = find(data, safeId);
        if (existing == null) {
            reminders.add(saved);
            return data.withReminders(reminders);
        }
        reminders.set(reminders.indexOf(existing), saved);
        WorldData changed = data.withReminders(reminders);
        boolean rulesChanged = !existing.conditions().equals(saved.conditions())
                || !existing.policy().equals(saved.policy());
        return rulesChanged ? withoutState(changed, safeId) : changed;
    }

    /** Adds a new enabled one-shot reminder. Returns the same instance if it is not valid. */
    public static WorldData add(WorldData data, String message, List<Condition> conditions) {
        return save(data, null, message, conditions, FiringPolicy.ONE_SHOT, true);
    }

    /** Deletes a reminder and its firing state. */
    public static WorldData delete(WorldData data, String id) {
        Reminder existing = find(data, id);
        if (existing == null) {
            return data;
        }
        List<Reminder> reminders = new ArrayList<>(data.reminders());
        reminders.remove(existing);
        return withoutState(data.withReminders(reminders), id);
    }

    /**
     * Turns a reminder on or off. Turning it on forgets whether its conditions held before, so if
     * they hold now it fires at the next check (unless it is a one-shot reminder that already fired).
     */
    public static WorldData setEnabled(WorldData data, String id, boolean enabled) {
        Reminder existing = find(data, id);
        if (existing == null || existing.enabled() == enabled) {
            return data;
        }
        List<Reminder> reminders = new ArrayList<>(data.reminders());
        reminders.set(reminders.indexOf(existing), new Reminder(existing.id(), existing.message(),
                existing.conditions(), existing.policy(), enabled));
        WorldData changed = data.withReminders(reminders);
        ReminderState state = data.firedState().get(id);
        if (!enabled || state == null || !state.lastMet()) {
            return changed;
        }
        Map<String, ReminderState> states = new LinkedHashMap<>(changed.firedState());
        states.put(id, new ReminderState(state.lastFiredAt(), false, state.unseen()));
        return changed.withFiredState(states);
    }

    /** Clears a reminder's firing state, so it behaves as new: it fires the next time its conditions hold. */
    public static WorldData rearm(WorldData data, String id) {
        return find(data, id) == null ? data : withoutState(data, id);
    }

    /** True for a one-shot reminder that has already fired and will not fire again until re-armed. */
    public static boolean isSpent(WorldData data, Reminder reminder) {
        ReminderState state = data.firedState().get(reminder.id());
        return reminder.policy().mode() == FiringPolicy.Mode.ONE_SHOT && state != null
                && state.lastFiredAt() != null;
    }

    /** True if the reminder has firing state to clear. */
    public static boolean canRearm(WorldData data, String id) {
        return data.firedState().containsKey(id);
    }

    /** Keeps a number within 0 and {@link #MAX_NUMBER}. */
    public static int clampNumber(long value) {
        return (int) Math.max(0, Math.min(MAX_NUMBER, value));
    }

    private static FiringPolicy clean(FiringPolicy policy) {
        if (policy == null || policy.mode() != FiringPolicy.Mode.REPEATING) {
            return FiringPolicy.ONE_SHOT;
        }
        return FiringPolicy.repeating(Math.min(MAX_COOLDOWN_SECONDS, policy.cooldownSeconds()));
    }

    private static WorldData withoutState(WorldData data, String id) {
        if (!data.firedState().containsKey(id)) {
            return data;
        }
        Map<String, ReminderState> states = new LinkedHashMap<>(data.firedState());
        states.remove(id);
        return data.withFiredState(states);
    }

    /** Cuts text to a length without splitting a surrogate pair. */
    private static String cut(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
        return text.substring(0, end).strip();
    }
}
