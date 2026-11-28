package io.github.bpickering2108.remindme.client.reminder;

import io.github.bpickering2108.remindme.client.ClientConfig;
import io.github.bpickering2108.remindme.client.ClientState;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/** Shows fired reminders as toasts in the top right corner, one toast per reminder. */
public final class ReminderToasts {

    private ReminderToasts() {
    }

    /**
     * @param markSeen true to clear the reminders' "unseen" flag, because the toast is how the
     *                 player sees them
     */
    public static void show(Minecraft minecraft, List<Reminder> fired, boolean markSeen) {
        if (fired.isEmpty()) {
            return;
        }
        long millis = ClientConfig.toastDurationSeconds() * 1000L;
        Component title = Component.translatable("notetoself.toast.title");
        for (Reminder reminder : fired) {
            // A fresh ID per toast, so several reminders queue up instead of replacing each other.
            SystemToast.SystemToastId id = new SystemToast.SystemToastId(millis);
            minecraft.getToasts().addToast(SystemToast.multiline(minecraft, id, title,
                    Component.literal(reminder.message())));
        }
        NotebookSession session = ClientState.session();
        if (markSeen && session != null) {
            List<String> ids = fired.stream().map(Reminder::id).toList();
            session.update(data -> ReminderEngine.markSeen(data, ids));
        }
    }
}
