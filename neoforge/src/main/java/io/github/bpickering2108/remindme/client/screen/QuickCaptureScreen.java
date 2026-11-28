package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.client.Messages;
import io.github.bpickering2108.remindme.core.notebook.Notebook;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * A single-line box for capturing a note quickly. Enter saves and closes; Escape cancels. It does
 * not pause the game, like the chat box.
 */
public final class QuickCaptureScreen extends Screen {

    /** Same as the chat box limit, so quick notes and {@code /note} behave alike. */
    private static final int MAX_LENGTH = 256;
    private static final int BOX_HEIGHT = 20;
    private static final int MAX_BOX_WIDTH = 300;

    private final NotebookSession session;
    private String text = "";
    private EditBox box;

    public QuickCaptureScreen(NotebookSession session) {
        super(Component.translatable("notetoself.capture.title"));
        this.session = session;
    }

    @Override
    protected void init() {
        int boxWidth = Math.min(MAX_BOX_WIDTH, width - 20);
        box = new EditBox(font, (width - boxWidth) / 2, height / 2 - BOX_HEIGHT / 2, boxWidth, BOX_HEIGHT, title);
        box.setMaxLength(MAX_LENGTH);
        box.setValue(text);
        box.setHint(Component.translatable("notetoself.capture.hint").withStyle(ChatFormatting.DARK_GRAY));
        box.setEditable(session.canEdit());
        box.setResponder(value -> text = value);
        addRenderableWidget(box);
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(box);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            Guard.run("saving a quick note", this::submit);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            int centre = width / 2;
            graphics.drawCenteredString(font, title, centre, box.getY() - font.lineHeight - 6, -1);
            Component help = session.canEdit()
                    ? Component.translatable("notetoself.capture.help")
                    : Messages.unavailable(session);
            int colour = session.canEdit() ? 0xFFA0A0A0 : 0xFFFF5555;
            graphics.drawCenteredString(font, help, centre, box.getY() + BOX_HEIGHT + 6, colour);
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing QuickCaptureScreen", e);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void submit() {
        if (session.canEdit() && !Notebook.cleanNote(text).isEmpty()) {
            session.update(data -> Notebook.add(data, text, session.now()));
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("notetoself.capture.saved"), true);
            }
        }
        onClose();
    }
}
