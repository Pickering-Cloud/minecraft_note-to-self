package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.notebook.Notebook;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Full-size multi-line editor for one note. Save writes the note and returns to the notebook;
 * Cancel or Escape returns without saving. The text being edited is kept across window resizes.
 */
final class NoteEditScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 100;
    private static final int MAX_EDITOR_WIDTH = 400;
    private static final int EDITOR_TOP = 26;

    private final Screen parent;
    private final NotebookSession session;
    private final String noteId;
    private String text;

    private MultiLineEditBox editor;
    private Button saveButton;

    /**
     * @param noteId the note to edit, or null to write a new one
     */
    NoteEditScreen(Screen parent, NotebookSession session, String noteId) {
        super(Component.translatable(noteId == null ? "notetoself.edit.title.new" : "notetoself.edit.title.edit"));
        this.parent = parent;
        this.session = session;
        this.noteId = noteId;
        Note note = noteId == null ? null : Notebook.find(session.data(), noteId);
        this.text = note == null ? "" : note.text();
    }

    @Override
    protected void init() {
        int editorWidth = Math.min(MAX_EDITOR_WIDTH, width - 20);
        int left = (width - editorWidth) / 2;
        int buttonsY = height - BUTTON_HEIGHT - GAP * 2;
        int editorHeight = Math.max(BUTTON_HEIGHT, buttonsY - EDITOR_TOP - GAP * 3);

        editor = new MultiLineEditBox(font, left, EDITOR_TOP, editorWidth, editorHeight,
                Component.translatable("notetoself.edit.placeholder"), title);
        editor.setCharacterLimit(Notebook.MAX_NOTE_LENGTH);
        editor.setValue(text);
        editor.setValueListener(this::onTextChanged);
        addRenderableWidget(editor);

        int buttonsX = (width - 2 * BUTTON_WIDTH - GAP) / 2;
        saveButton = addRenderableWidget(Button.builder(Component.translatable("notetoself.edit.save"),
                        b -> Guard.run("saving a note", this::save))
                .bounds(buttonsX, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(buttonsX + BUTTON_WIDTH + GAP, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        updateSaveButton();
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(editor);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, 10, -1);
            Component counter = Component.translatable("notetoself.edit.counter", text.length(), Notebook.MAX_NOTE_LENGTH);
            int right = editor.getX() + editor.getWidth();
            graphics.drawString(font, counter, right - font.width(counter), editor.getY() + editor.getHeight() + 2, 0xFFA0A0A0);
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing NoteEditScreen", e);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private void onTextChanged(String value) {
        text = value;
        updateSaveButton();
    }

    private void updateSaveButton() {
        if (saveButton != null) {
            saveButton.active = session.canEdit() && !Notebook.cleanNote(text).isEmpty();
        }
    }

    private void save() {
        session.update(data -> noteId == null
                ? Notebook.add(data, text, session.now())
                : Notebook.edit(data, noteId, text, session.now()));
        onClose();
    }
}
