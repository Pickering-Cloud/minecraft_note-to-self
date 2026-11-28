package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.Note;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;

/** Scrolling list of notes, one line each, showing the first line of the note. */
final class NoteList extends ObjectSelectionList<NoteList.Entry> {

    static final int ROW_HEIGHT = 18;
    private static final int MAX_ROW_WIDTH = 320;
    private static final long DOUBLE_CLICK_MS = 250;
    private static final String ELLIPSIS = "...";
    private static final Component PINNED = Component.translatable("notetoself.notebook.pinned")
            .withStyle(ChatFormatting.GOLD);

    private final NotebookScreen screen;

    NoteList(Minecraft minecraft, NotebookScreen screen, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.screen = screen;
    }

    /** Replaces the entries, keeping the note with {@code selectedId} selected if it still exists. */
    void setNotes(List<Note> notes, String selectedId) {
        clearEntries();
        Entry selected = null;
        for (Note note : notes) {
            Entry entry = new Entry(note);
            addEntry(entry);
            if (note.id().equals(selectedId)) {
                selected = entry;
            }
        }
        super.setSelected(selected);
        if (selected != null) {
            ensureVisible(selected);
        }
    }

    int indexOfSelected() {
        Entry selected = getSelected();
        return selected == null ? -1 : children().indexOf(selected);
    }

    int size() {
        return children().size();
    }

    @Override
    public void setSelected(Entry entry) {
        super.setSelected(entry);
        screen.onSelectionChanged();
    }

    @Override
    public int getRowWidth() {
        return Math.max(0, Math.min(MAX_ROW_WIDTH, width - 24));
    }

    /** One note in the list. */
    final class Entry extends ObjectSelectionList.Entry<Entry> {

        final Note note;
        private final String firstLine;
        private final boolean multiLine;
        private long lastClickTime;

        Entry(Note note) {
            this.note = note;
            String text = note.text();
            int lineEnd = text.indexOf('\n');
            this.firstLine = lineEnd < 0 ? text : text.substring(0, lineEnd);
            this.multiLine = lineEnd >= 0;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            try {
                Font font = minecraft.font;
                int x = left + 2;
                int y = top + (height - font.lineHeight) / 2;
                int maxRight = left + width - 2;
                if (note.pinned()) {
                    x = graphics.drawString(font, PINNED, x, y, -1) + font.width(" ");
                }
                graphics.drawString(font, fit(font, maxRight - x), x, y, -1);
            } catch (RuntimeException | LinkageError e) {
                // Drawing errors would otherwise crash the game.
                Guard.report("drawing NoteList", e);
            }
        }

        /** The first line, cut with "..." to fit, and marked with "..." if the note has more lines. */
        private String fit(Font font, int available) {
            if (available <= 0) {
                return "";
            }
            String shown = multiLine ? firstLine + " " + ELLIPSIS : firstLine;
            if (font.width(shown) <= available) {
                return shown;
            }
            int room = available - font.width(ELLIPSIS);
            return room <= 0 ? "" : font.plainSubstrByWidth(firstLine, room) + ELLIPSIS;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            setSelected(this);
            long now = Util.getMillis();
            if (now - lastClickTime < DOUBLE_CLICK_MS) {
                screen.editSelected();
            }
            lastClickTime = now;
            return true;
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (CommonInputs.selected(keyCode)) {
                setSelected(this);
                screen.editSelected();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public Component getNarration() {
            return Component.translatable("narrator.select", firstLine);
        }
    }
}
