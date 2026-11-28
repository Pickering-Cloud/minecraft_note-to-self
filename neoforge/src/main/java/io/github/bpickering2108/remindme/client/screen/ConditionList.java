package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.core.model.Condition;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;

/** The conditions of the reminder being edited, one line each. */
final class ConditionList extends ObjectSelectionList<ConditionList.Entry> {

    private static final int ROW_HEIGHT = 16;
    private static final int MAX_ROW_WIDTH = 320;
    private static final long DOUBLE_CLICK_MS = 250;

    private final ReminderEditScreen screen;

    ConditionList(Minecraft minecraft, ReminderEditScreen screen, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.screen = screen;
    }

    void setConditions(List<Condition> conditions, int selectedIndex) {
        clearEntries();
        for (int i = 0; i < conditions.size(); i++) {
            addEntry(new Entry(i, conditions.get(i)));
        }
        Entry selected = selectedIndex >= 0 && selectedIndex < children().size() ? children().get(selectedIndex) : null;
        super.setSelected(selected);
    }

    int selectedIndex() {
        Entry selected = getSelected();
        return selected == null ? -1 : selected.index;
    }

    int size() {
        return children().size();
    }

    @Override
    public void setSelected(Entry entry) {
        super.setSelected(entry);
        screen.onConditionSelected();
    }

    @Override
    public int getRowWidth() {
        return Math.max(0, Math.min(MAX_ROW_WIDTH, width - 24));
    }

    /** One condition. */
    final class Entry extends ObjectSelectionList.Entry<Entry> {

        final int index;
        private final Component text;
        private long lastClickTime;

        Entry(int index, Condition condition) {
            this.index = index;
            this.text = ConditionText.describe(condition);
        }

        @Override
        public void render(GuiGraphics graphics, int rowIndex, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            Font font = minecraft.font;
            String shown = font.plainSubstrByWidth(text.getString(), width - 4);
            graphics.drawString(font, shown, left + 2, top + (height - font.lineHeight) / 2, -1);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            setSelected(this);
            long now = Util.getMillis();
            if (now - lastClickTime < DOUBLE_CLICK_MS) {
                screen.editCondition();
            }
            lastClickTime = now;
            return true;
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (CommonInputs.selected(keyCode)) {
                setSelected(this);
                screen.editCondition();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public Component getNarration() {
            return Component.translatable("narrator.select", text);
        }
    }
}
