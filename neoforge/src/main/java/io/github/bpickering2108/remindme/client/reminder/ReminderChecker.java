package io.github.bpickering2108.remindme.client.reminder;

import io.github.bpickering2108.remindme.client.ClientConfig;
import io.github.bpickering2108.remindme.client.ClientState;
import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Decides when reminders are checked. The first check of a visit is the login check, run by the
 * welcome-screen trigger once the player is in the world (so the inventory has arrived from the
 * server). After that, reminders are checked when the inventory changes (at most every
 * {@value #MIN_GAP_TICKS} ticks) and otherwise every {@code checkIntervalTicks}.
 *
 * <p>Per tick, while nothing is due, this costs a couple of integer comparisons.
 */
public final class ReminderChecker {

    /** Shortest gap between two checks, so picking up a stream of items does not check every tick. */
    static final int MIN_GAP_TICKS = 5;

    private static boolean started;
    private static int ticksSinceCheck;
    private static int lastInventoryChange;

    private ReminderChecker() {
    }

    /** Called on leaving a world. */
    public static void reset() {
        started = false;
        ticksSinceCheck = 0;
        lastInventoryChange = 0;
    }

    /**
     * Runs the login check and starts regular checks. Returns the reminders that fired, already
     * marked as unseen; the caller decides how to show them.
     */
    public static List<Reminder> loginCheck(Minecraft minecraft) {
        started = true;
        ticksSinceCheck = 0;
        if (minecraft.player != null) {
            lastInventoryChange = minecraft.player.getInventory().getTimesChanged();
        }
        return check(minecraft, true);
    }

    /**
     * Regular checks, after the login check. If a check fails, checks stop until the player next
     * joins a world, so a persistent problem is logged once and costs nothing afterwards.
     */
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!started) {
            return;
        }
        try {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player == null) {
                return;
            }
            ticksSinceCheck++;
            int inventoryChange = player.getInventory().getTimesChanged();
            boolean inventoryChanged = inventoryChange != lastInventoryChange;
            boolean due = ticksSinceCheck >= ClientConfig.checkIntervalTicks()
                    || (inventoryChanged && ticksSinceCheck >= MIN_GAP_TICKS);
            if (!due) {
                return;
            }
            ticksSinceCheck = 0;
            lastInventoryChange = inventoryChange;
            ReminderToasts.show(minecraft, check(minecraft, false), true);
        } catch (RuntimeException | LinkageError e) {
            started = false;
            Guard.report("checking reminders (paused until you next join a world)", e);
        }
    }

    /**
     * A snapshot of the player right now, for showing progress in screens, or null when not in a
     * world.
     *
     * @param tags item tags (without {@code #}) to count
     */
    public static PlayerSnapshot snapshotNow(Minecraft minecraft, Set<String> tags) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return null;
        }
        return SnapshotBuilder.build(player, level, tags, false);
    }

    private static List<Reminder> check(Minecraft minecraft, boolean login) {
        NotebookSession session = ClientState.session();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (session == null || !session.canEdit() || player == null || level == null
                || !ReminderEngine.hasEnabledReminders(session.data())) {
            return List.of();
        }
        PlayerSnapshot snapshot = SnapshotBuilder.build(player, level,
                ReminderEngine.referencedTags(session.data()), login);
        List<Reminder> fired = new ArrayList<>();
        session.update(data -> evaluate(data, snapshot, session, fired));
        return fired;
    }

    private static WorldData evaluate(WorldData data, PlayerSnapshot snapshot, NotebookSession session,
            List<Reminder> fired) {
        ReminderEngine.Evaluation result = ReminderEngine.evaluate(data, snapshot, session.now());
        fired.addAll(result.fired());
        return result.data();
    }
}
