package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.GameIds;
import io.github.bpickering2108.remindme.client.Guard;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;

/** The rows of a {@link PickerScreen}: an optional item icon, the name and the ID. */
final class ChoiceList extends ObjectSelectionList<ChoiceList.Entry> {

    private static final int ROW_HEIGHT = 20;
    private static final int MAX_ROW_WIDTH = 320;
    private static final int ICON_SIZE = 16;
    private static final long DOUBLE_CLICK_MS = 250;
    private static final int ID_COLOUR = 0xFF808080;

    private final PickerScreen screen;

    ChoiceList(Minecraft minecraft, PickerScreen screen, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.screen = screen;
    }

    void setChoices(List<GameIds.Choice> choices, String selectedId) {
        clearEntries();
        Entry selected = null;
        for (GameIds.Choice choice : choices) {
            Entry entry = new Entry(choice);
            addEntry(entry);
            if (choice.id().equals(selectedId)) {
                selected = entry;
            }
        }
        setScrollAmount(0);
        super.setSelected(selected);
        if (selected != null) {
            centerScrollOn(selected);
        }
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

    /** One choice. */
    final class Entry extends ObjectSelectionList.Entry<Entry> {

        final GameIds.Choice choice;
        private long lastClickTime;

        Entry(GameIds.Choice choice) {
            this.choice = choice;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            try {
                Font font = minecraft.font;
                int x = left + 2;
                if (!choice.icon().isEmpty()) {
                    graphics.renderFakeItem(choice.icon(), x, top + (height - ICON_SIZE) / 2);
                }
                x += ICON_SIZE + 4;
                int y = top + (height - font.lineHeight) / 2;
                int right = left + width - 2;
                String label = choice.label().getString();
                String id = choice.id();
                if (label.equals(id)) {
                    graphics.drawString(font, font.plainSubstrByWidth(id, right - x), x, y, -1);
                    return;
                }
                int labelEnd = graphics.drawString(font, font.plainSubstrByWidth(label, (right - x) / 2), x, y, -1);
                int idX = labelEnd + font.width(" ");
                graphics.drawString(font, font.plainSubstrByWidth(id, Math.max(0, right - idX)), idX, y, ID_COLOUR);
            } catch (RuntimeException | LinkageError e) {
                // Drawing errors would otherwise crash the game.
                Guard.report("drawing ChoiceList", e);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            setSelected(this);
            long now = Util.getMillis();
            if (now - lastClickTime < DOUBLE_CLICK_MS) {
                screen.pick();
            }
            lastClickTime = now;
            return true;
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (CommonInputs.selected(keyCode)) {
                setSelected(this);
                screen.pick();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public Component getNarration() {
            return Component.translatable("narrator.select", choice.label().getString() + " " + choice.id());
        }
    }
}
