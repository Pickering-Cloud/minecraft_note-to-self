package io.github.bpickering2108.remindme.core.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Everything Note to Self stores for one world (a singleplayer save or a multiplayer server).
 *
 * <p>Instances are immutable. The {@code with...} methods return modified copies, which makes
 * it safe to hand a snapshot to the background save thread.
 *
 * @param schemaVersion storage format version this data was read from or will be written as
 * @param goal          the "current goal" line, empty if none
 * @param notes         the player's notes
 * @param reminders     the player's reminders
 * @param firedState    firing state keyed by reminder ID
 */
public record WorldData(
        int schemaVersion,
        String goal,
        List<Note> notes,
        List<Reminder> reminders,
        Map<String, ReminderState> firedState) {

    /** The storage format version written by this build. Bump it only together with a migration. */
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public WorldData {
        goal = Normalise.text(goal);
        notes = notes == null ? List.of() : notes.stream().filter(Objects::nonNull).toList();
        reminders = reminders == null ? List.of() : reminders.stream().filter(Objects::nonNull).toList();
        firedState = firedState == null ? Map.of() : copyWithoutNulls(firedState);
    }

    /** Data for a world with nothing saved yet. */
    public static WorldData empty() {
        return new WorldData(CURRENT_SCHEMA_VERSION, "", List.of(), List.of(), Map.of());
    }

    /**
     * Returns a copy that is safe to use: missing values filled in, duplicate IDs replaced and
     * firing state for deleted reminders dropped. Applied after loading any file.
     */
    public WorldData normalised() {
        List<Note> safeNotes = new ArrayList<>();
        Set<String> noteIds = new HashSet<>();
        for (Note note : notes) {
            Note safe = note.normalised();
            safeNotes.add(noteIds.add(safe.id()) ? safe : safe.withId(freshId(noteIds)));
        }
        List<Reminder> safeReminders = new ArrayList<>();
        Set<String> reminderIds = new HashSet<>();
        for (Reminder reminder : reminders) {
            Reminder safe = reminder.normalised();
            safeReminders.add(reminderIds.add(safe.id()) ? safe : safe.withId(freshId(reminderIds)));
        }
        Map<String, ReminderState> safeState = new LinkedHashMap<>(firedState);
        safeState.keySet().retainAll(reminderIds);
        return new WorldData(schemaVersion, goal, safeNotes, safeReminders, safeState);
    }

    public WorldData withGoal(String newGoal) {
        return new WorldData(schemaVersion, newGoal, notes, reminders, firedState);
    }

    public WorldData withNotes(List<Note> newNotes) {
        return new WorldData(schemaVersion, goal, newNotes, reminders, firedState);
    }

    public WorldData withReminders(List<Reminder> newReminders) {
        return new WorldData(schemaVersion, goal, notes, newReminders, firedState);
    }

    public WorldData withFiredState(Map<String, ReminderState> newState) {
        return new WorldData(schemaVersion, goal, notes, reminders, newState);
    }

    public WorldData withSchemaVersion(int version) {
        return new WorldData(version, goal, notes, reminders, firedState);
    }

    private static String freshId(Set<String> taken) {
        String id = UUID.randomUUID().toString();
        taken.add(id);
        return id;
    }

    private static Map<String, ReminderState> copyWithoutNulls(Map<String, ReminderState> source) {
        Map<String, ReminderState> copy = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            if (key != null && value != null) {
                copy.put(key, value);
            }
        });
        return java.util.Collections.unmodifiableMap(copy);
    }
}
