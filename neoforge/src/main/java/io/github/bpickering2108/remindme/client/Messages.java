package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.storage.LoadResult;
import net.minecraft.network.chat.Component;

/** Player-facing messages shared by screens and commands. */
public final class Messages {

    private Messages() {
    }

    /** Explains why notes cannot be changed right now. */
    public static Component unavailable(NotebookSession session) {
        if (session == null) {
            return Component.translatable("remindme.error.generic");
        }
        if (!session.isOpen()) {
            return Component.translatable("remindme.notebook.no_world");
        }
        if (session.status() == LoadResult.Status.FUTURE_VERSION) {
            return Component.translatable("remindme.notebook.read_only.newer");
        }
        return Component.translatable("remindme.notebook.read_only.unreadable");
    }
}
