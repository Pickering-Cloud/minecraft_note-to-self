package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.RemindMeClient;
import io.github.bpickering2108.remindme.client.reminder.ReminderChecker;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.storage.WorldStore;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

/** Loads a world's notebook on joining and saves it on leaving. */
final class WorldEvents {

    private WorldEvents() {
    }

    static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        Guard.run("loading notes for this world", () -> {
            NotebookSession session = ClientState.session();
            if (session == null) {
                return;
            }
            String key = CurrentWorld.key(Minecraft.getInstance());
            if (key == null) {
                session.close();
                RemindMeClient.LOGGER.warn("Note to Self could not identify this world, so the notebook is unavailable");
                return;
            }
            ReminderChecker.reset();
            GameIds.clearCache();
            session.open(key);
            RemindMeClient.LOGGER.info("Note to Self loaded notes for {} ({})", key, session.status());
            LoginScreenTrigger.onJoined();
        });
    }

    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Guard.run("saving notes on leaving the world", () -> {
            LoginScreenTrigger.onLeft();
            ReminderChecker.reset();
            GameIds.clearCache();
            NotebookSession session = ClientState.session();
            if (session != null) {
                session.close();
            }
        });
    }

    static void onShutdown(GameShuttingDownEvent event) {
        Guard.run("saving notes on shutdown", () -> {
            NotebookSession session = ClientState.session();
            if (session != null) {
                session.close();
            }
            WorldStore store = ClientState.store();
            if (store != null) {
                store.close();
            }
        });
    }
}
