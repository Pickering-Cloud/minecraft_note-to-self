package io.github.bpickering2108.remindme.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.bpickering2108.remindme.core.notebook.Notebook;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** The client-side {@code /note <text>} command, which adds a note to the current world. */
final class NoteCommand {

    private static final String TEXT = "text";

    private NoteCommand() {
    }

    static void register(RegisterClientCommandsEvent event) {
        Guard.run("registering /note", () -> event.getDispatcher().register(
                Commands.literal("note")
                        .then(Commands.argument(TEXT, StringArgumentType.greedyString())
                                .executes(NoteCommand::addNote))));
    }

    private static int addNote(CommandContext<CommandSourceStack> context) {
        String text = StringArgumentType.getString(context, TEXT);
        CommandSourceStack source = context.getSource();
        NotebookSession session = ClientState.session();
        if (session == null || !session.canEdit()) {
            source.sendFailure(Messages.unavailable(session));
            return 0;
        }
        if (Notebook.cleanNote(text).isEmpty()) {
            source.sendFailure(Component.translatable("notetoself.command.note.empty"));
            return 0;
        }
        boolean saved = Guard.run("adding a note from /note",
                () -> session.update(data -> Notebook.add(data, text, session.now())));
        if (!saved) {
            source.sendFailure(Component.translatable("notetoself.error.generic"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("notetoself.command.note.added"), false);
        return 1;
    }
}
