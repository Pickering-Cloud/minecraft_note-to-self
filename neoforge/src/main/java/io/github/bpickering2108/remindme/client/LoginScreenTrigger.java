package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.client.reminder.ReminderChecker;
import io.github.bpickering2108.remindme.client.reminder.ReminderToasts;
import io.github.bpickering2108.remindme.client.screen.WelcomeScreen;
import io.github.bpickering2108.remindme.core.login.Card;
import io.github.bpickering2108.remindme.core.login.LoginCards;
import io.github.bpickering2108.remindme.core.model.Config;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Runs the login reminder check and opens the welcome-back screen, once per join. Reminders that
 * fired at login (or earlier without being seen) appear as cards on the welcome screen, or as
 * toasts if the screen does not open.
 *
 * <p>Joining a world first shows the terrain loading screen, and other mods may open their own
 * screens, so both wait until the player is in the world with no screen open. By then the server
 * has sent the inventory, so the login check sees what the player is really carrying.
 */
final class LoginScreenTrigger {

    private static boolean pending;

    private LoginScreenTrigger() {
    }

    static void onJoined() {
        pending = true;
    }

    static void onLeft() {
        pending = false;
    }

    /** One boolean check per tick while nothing is pending. */
    static void onClientTick(ClientTickEvent.Post event) {
        if (!pending) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        try {
            if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) {
                return;
            }
        } catch (RuntimeException | LinkageError e) {
            pending = false;
            Guard.report("waiting to open the welcome-back screen", e);
            return;
        }
        pending = false;
        Guard.run("checking reminders on joining", () -> ReminderChecker.loginCheck(minecraft));
        Guard.run("opening the welcome-back screen", () -> show(minecraft));
    }

    private static void show(Minecraft minecraft) {
        NotebookSession session = ClientState.session();
        if (session == null || !session.isOpen()) {
            return;
        }
        Config config = ClientConfig.snapshot();
        boolean newWorld = session.isNewWorld();
        List<Card> cards = LoginCards.build(session.data(), newWorld && config.showTutorial());
        if (LoginCards.shouldShow(config.loginScreen(), cards)) {
            // Fired reminders appear as cards and count as seen when the screen closes.
            minecraft.setScreen(new WelcomeScreen(session, cards, newWorld));
            return;
        }
        List<Reminder> unseen = ReminderEngine.unseen(session.data());
        ReminderToasts.show(minecraft, unseen, true);
    }
}
