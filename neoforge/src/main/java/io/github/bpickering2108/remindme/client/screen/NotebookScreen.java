package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.client.Messages;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.notebook.Notebook;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The notebook: the current goal, the list of notes and buttons to manage them. Widgets are
 * rebuilt from the session's data whenever the screen is (re)initialised, so resizing the window
 * or returning from the edit screen always shows the saved state.
 */
public final class NotebookScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 320;
    private static final int TITLE_Y = 8;
    private static final int GOAL_LABEL_Y = 22;
    private static final int GOAL_Y = 32;
    private static final int LIST_TOP = 58;
    private static final int FOOTER_HEIGHT = 2 * BUTTON_HEIGHT + 3 * GAP;
    private static final int DELETE_PREVIEW_LENGTH = 40;

    private final NotebookSession session;
    private String goalText;
    private String selectedId;

    private NoteList list;
    private Button newButton;
    private Button editButton;
    private Button deleteButton;
    private Button pinButton;
    private Button upButton;
    private Button downButton;

    public NotebookScreen(NotebookSession session) {
        super(Component.translatable("notetoself.notebook.title"));
        this.session = session;
        this.goalText = session.data().goal();
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20);
        int left = (width - contentWidth) / 2;

        EditBox goalBox = new EditBox(font, left, GOAL_Y, contentWidth, BUTTON_HEIGHT,
                Component.translatable("notetoself.notebook.goal"));
        goalBox.setMaxLength(Notebook.MAX_GOAL_LENGTH);
        goalBox.setValue(goalText);
        goalBox.setHint(Component.translatable("notetoself.notebook.goal.hint").withStyle(ChatFormatting.DARK_GRAY));
        goalBox.setEditable(session.canEdit());
        goalBox.setResponder(this::onGoalChanged);
        addRenderableWidget(goalBox);

        int footerTop = height - FOOTER_HEIGHT;
        list = new NoteList(minecraft, this, width, Math.max(0, footerTop - LIST_TOP - GAP), LIST_TOP);
        addRenderableWidget(list);

        int buttonWidth = Math.max(40, (contentWidth - 3 * GAP) / 4);
        int rowWidth = 4 * buttonWidth + 3 * GAP;
        int x = (width - rowWidth) / 2;
        int row1 = footerTop + GAP;
        int row2 = row1 + BUTTON_HEIGHT + GAP;
        int step = buttonWidth + GAP;

        newButton = button("notetoself.notebook.new", x, row1, buttonWidth, this::newNote);
        editButton = button("notetoself.notebook.edit", x + step, row1, buttonWidth, this::editSelected);
        deleteButton = button("notetoself.notebook.delete", x + 2 * step, row1, buttonWidth, this::deleteSelected);
        pinButton = button("notetoself.notebook.pin", x + 3 * step, row1, buttonWidth, this::togglePin);
        upButton = button("notetoself.notebook.move_up", x, row2, buttonWidth, () -> moveSelected(-1));
        downButton = button("notetoself.notebook.move_down", x + step, row2, buttonWidth, () -> moveSelected(1));
        button("notetoself.notebook.reminders", x + 2 * step, row2, buttonWidth,
                () -> minecraft.setScreen(new ReminderListScreen(this, session)));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(x + 3 * step, row2, buttonWidth, BUTTON_HEIGHT).build());

        list.setNotes(Notebook.ordered(session.data()), selectedId);
        updateButtons();
    }

    private Button button(String key, int x, int y, int buttonWidth, Runnable action) {
        return addRenderableWidget(Button.builder(Component.translatable(key),
                        b -> Guard.run("using the notebook", action))
                .bounds(x, y, buttonWidth, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, TITLE_Y, -1);
            int left = (width - Math.min(MAX_CONTENT_WIDTH, width - 20)) / 2;
            graphics.drawString(font, Component.translatable("notetoself.notebook.goal"), left, GOAL_LABEL_Y, 0xFFA0A0A0);
            int middleY = LIST_TOP + (height - FOOTER_HEIGHT - LIST_TOP) / 2 - font.lineHeight / 2;
            if (!session.canEdit()) {
                graphics.drawCenteredString(font, Messages.unavailable(session), width / 2, middleY, 0xFFFF5555);
            } else if (list.size() == 0) {
                graphics.drawCenteredString(font, Component.translatable("notetoself.notebook.empty"),
                        width / 2, middleY, 0xFFA0A0A0);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing NotebookScreen", e);
        }
    }

    void onSelectionChanged() {
        NoteList.Entry selected = list.getSelected();
        selectedId = selected == null ? null : selected.note.id();
        updateButtons();
    }

    void editSelected() {
        Note note = selectedNote();
        if (note != null && session.canEdit()) {
            minecraft.setScreen(new NoteEditScreen(this, session, note.id()));
        }
    }

    private void onGoalChanged(String value) {
        goalText = value;
        Guard.run("saving the goal", () -> session.update(data -> Notebook.setGoal(data, value)));
    }

    private void newNote() {
        if (session.canEdit()) {
            minecraft.setScreen(new NoteEditScreen(this, session, null));
        }
    }

    private void deleteSelected() {
        Note note = selectedNote();
        if (note == null || !session.canEdit()) {
            return;
        }
        String noteId = note.id();
        minecraft.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        Guard.run("deleting a note", () -> session.update(data -> Notebook.delete(data, noteId)));
                        selectedId = null;
                    }
                    minecraft.setScreen(this);
                },
                Component.translatable("notetoself.notebook.delete.title"),
                Component.translatable("notetoself.notebook.delete.message", preview(note.text())),
                Component.translatable("notetoself.notebook.delete"),
                CommonComponents.GUI_CANCEL));
    }

    private void togglePin() {
        Note note = selectedNote();
        if (note != null) {
            session.update(data -> Notebook.setPinned(data, note.id(), !note.pinned()));
            refresh();
        }
    }

    private void moveSelected(int offset) {
        Note note = selectedNote();
        if (note != null) {
            session.update(data -> Notebook.move(data, note.id(), offset));
            refresh();
        }
    }

    private void refresh() {
        list.setNotes(Notebook.ordered(session.data()), selectedId);
        updateButtons();
    }

    private void updateButtons() {
        if (newButton == null) {
            // Selection can change while the list is being built, before the buttons exist.
            return;
        }
        Note note = selectedNote();
        boolean editable = session.canEdit();
        boolean selected = editable && note != null;
        int index = list.indexOfSelected();
        newButton.active = editable;
        editButton.active = selected;
        deleteButton.active = selected;
        pinButton.active = selected;
        pinButton.setMessage(Component.translatable(
                note != null && note.pinned() ? "notetoself.notebook.unpin" : "notetoself.notebook.pin"));
        upButton.active = selected && index > 0;
        downButton.active = selected && index >= 0 && index < list.size() - 1;
    }

    private Note selectedNote() {
        return selectedId == null ? null : Notebook.find(session.data(), selectedId);
    }

    private static String preview(String text) {
        int lineEnd = text.indexOf('\n');
        String firstLine = lineEnd < 0 ? text : text.substring(0, lineEnd);
        return firstLine.length() <= DELETE_PREVIEW_LENGTH
                ? firstLine
                : firstLine.substring(0, DELETE_PREVIEW_LENGTH) + "...";
    }
}
