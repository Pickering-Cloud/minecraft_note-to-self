package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.client.screen.WelcomeScreen;
import io.github.bpickering2108.remindme.core.login.Card;
import io.github.bpickering2108.remindme.core.login.LoginCards;
import io.github.bpickering2108.remindme.core.model.Config;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Opens the welcome-back screen once per join. Joining a world first shows the terrain loading
 * screen, and other mods may open their own screens, so the welcome screen waits until the player
 * is in the world with no screen open.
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
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) {
            return;
        }
        pending = false;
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
            minecraft.setScreen(new WelcomeScreen(session, cards, newWorld));
        }
    }
}
