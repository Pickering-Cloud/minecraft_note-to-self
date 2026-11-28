package io.github.bpickering2108.remindme.core.reminder;

import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.ReminderState;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks reminders against a player snapshot and decides which fire.
 *
 * <p>A reminder fires on the transition from "conditions not met" to "conditions met", never
 * merely because they are still met. Whether its conditions were met at the last check is saved
 * with the world, so leaving and rejoining does not fire it again. A one-shot reminder fires once;
 * a repeating one fires on each transition unless it is still within its cooldown, in which case
 * that transition is skipped.
 *
 * <p>All methods are pure: they return new data and leave their inputs alone.
 */
public final class ReminderEngine {

    private ReminderEngine() {
    }

    /**
     * The outcome of one check.
     *
     * @param data  the world data with updated firing state; the same instance if nothing changed
     * @param fired reminders that fired in this check, in list order
     */
    public record Evaluation(WorldData data, List<Reminder> fired) {

        public Evaluation {
            fired = List.copyOf(fired);
        }
    }

    /** Checks every enabled reminder. Disabled reminders are skipped and their state kept. */
    public static Evaluation evaluate(WorldData data, PlayerSnapshot player, Instant now) {
        Map<String, ReminderState> states = new LinkedHashMap<>(data.firedState());
        List<Reminder> fired = new ArrayList<>();
        boolean changed = false;
        for (Reminder reminder : data.reminders()) {
            if (!reminder.enabled()) {
                continue;
            }
            ReminderState before = states.getOrDefault(reminder.id(), ReminderState.INITIAL);
            boolean met = Conditions.allHold(reminder.conditions(), player);
            boolean fires = met && !before.lastMet() && mayFire(reminder.policy(), before, now);
            ReminderState after = new ReminderState(
                    fires ? now : before.lastFiredAt(), met, fires || before.unseen());
            if (fires) {
                fired.add(reminder);
            }
            if (!after.equals(before)) {
                states.put(reminder.id(), after);
                changed = true;
            }
        }
        return new Evaluation(changed ? data.withFiredState(states) : data, fired);
    }

    /**
     * Whether the policy allows firing now. A one-shot reminder that has fired never fires again.
     * A repeating one waits for its cooldown; if the last firing is in the future (the clock went
     * back), the cooldown counts as over so the reminder cannot get stuck.
     */
    static boolean mayFire(FiringPolicy policy, ReminderState state, Instant now) {
        Instant last = state.lastFiredAt();
        if (last == null) {
            return true;
        }
        if (policy == null || policy.mode() != FiringPolicy.Mode.REPEATING) {
            return false;
        }
        if (now.isBefore(last)) {
            return true;
        }
        return !now.isBefore(last.plus(Duration.ofSeconds(Math.max(0, policy.cooldownSeconds()))));
    }

    /** Clears the "unseen" flag of the given reminders, for example once the player has seen them. */
    public static WorldData markSeen(WorldData data, Collection<String> reminderIds) {
        Map<String, ReminderState> states = new LinkedHashMap<>(data.firedState());
        boolean changed = false;
        for (String id : reminderIds) {
            ReminderState state = states.get(id);
            if (state != null && state.unseen()) {
                states.put(id, new ReminderState(state.lastFiredAt(), state.lastMet(), false));
                changed = true;
            }
        }
        return changed ? data.withFiredState(states) : data;
    }

    /** Reminders that fired but have not been seen yet, in list order. */
    public static List<Reminder> unseen(WorldData data) {
        List<Reminder> result = new ArrayList<>();
        for (Reminder reminder : data.reminders()) {
            ReminderState state = data.firedState().get(reminder.id());
            if (state != null && state.unseen()) {
                result.add(reminder);
            }
        }
        return result;
    }

    /**
     * Item tags used by enabled reminders, without the {@code #}. The adapter only needs to count
     * these when it builds a snapshot.
     */
    public static Set<String> referencedTags(WorldData data) {
        Set<String> tags = new LinkedHashSet<>();
        for (Reminder reminder : data.reminders()) {
            if (reminder.enabled()) {
                tags.addAll(tagsIn(reminder.conditions()));
            }
        }
        return tags;
    }

    /** Item tags (without the {@code #}, in full form) used by some conditions. */
    public static Set<String> tagsIn(List<Condition> conditions) {
        Set<String> tags = new LinkedHashSet<>();
        for (Condition condition : conditions) {
            String item = condition instanceof Condition.Inventory inventory ? Ids.full(inventory.item()) : "";
            if (item.startsWith("#") && item.length() > 1) {
                tags.add(item.substring(1));
            }
        }
        return tags;
    }

    /** True if there is at least one enabled reminder, so the adapter can skip building snapshots otherwise. */
    public static boolean hasEnabledReminders(WorldData data) {
        for (Reminder reminder : data.reminders()) {
            if (reminder.enabled()) {
                return true;
            }
        }
        return false;
    }
}
