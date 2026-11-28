package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.storage.WorldStore;
import java.nio.file.Path;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;

/** Creates the mod's objects and registers its event listeners. */
public final class ClientSetup {

    private ClientSetup() {
    }

    /** Called once from the mod constructor. */
    public static void start(IEventBus modBus) {
        Path directory = FMLPaths.GAMEDIR.get().resolve("remindme").resolve("worlds");
        WorldStore store = new WorldStore(directory, LoggerReporter.INSTANCE);
        ClientState.init(store, new NotebookSession(store));

        modBus.addListener(KeyBindings::register);
        NeoForge.EVENT_BUS.addListener(KeyBindings::onClientTick);
        NeoForge.EVENT_BUS.addListener(NoteCommand::register);
        NeoForge.EVENT_BUS.addListener(WorldEvents::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(WorldEvents::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(WorldEvents::onShutdown);
    }
}
