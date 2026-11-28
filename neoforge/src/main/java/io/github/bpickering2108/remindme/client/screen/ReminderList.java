package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;

/** The world's reminders: the message on the first line, the status and conditions on the second. */
final class ReminderList extends ObjectSelectionList<ReminderList.Entry> {

    private static final int ROW_HEIGHT = 24;
    private static final int MAX_ROW_WIDTH = 320;
    private static final long DOUBLE_CLICK_MS = 250;
    private static final int DETAIL_COLOUR = 0xFF909090;
    private static final int DISABLED_COLOUR = 0xFF707070;

    private final ReminderListScreen screen;

    ReminderList(Minecraft minecraft, ReminderListScreen screen, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.screen = screen;
    }

    void setReminders(WorldData data, String selectedId) {
        clearEntries();
        Entry selected = null;
        for (Reminder reminder : data.reminders()) {
            Entry entry = new Entry(reminder, status(data, reminder), ConditionText.summary(reminder.conditions()));
            addEntry(entry);
            if (reminder.id().equals(selectedId)) {
                selected = entry;
            }
        }
        super.setSelected(selected);
        if (selected != null) {
            ensureVisible(selected);
        }
    }

    private static Component status(WorldData data, Reminder reminder) {
        if (!reminder.enabled()) {
            return Component.translatable("remindme.reminders.status.off").withStyle(ChatFormatting.DARK_GRAY);
        }
        if (Reminders.isSpent(data, reminder)) {
            return Component.translatable("remindme.reminders.status.fired").withStyle(ChatFormatting.GREEN);
        }
        if (reminder.policy().mode() == FiringPolicy.Mode.REPEATING) {
            return Component.translatable("remindme.reminders.status.repeats").withStyle(ChatFormatting.AQUA);
        }
        return Component.translatable("remindme.reminders.status.waiting").withStyle(ChatFormatting.YELLOW);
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

    /** One reminder. */
    final class Entry extends ObjectSelectionList.Entry<Entry> {

        final Reminder reminder;
        private final Component status;
        private final String details;
        private long lastClickTime;

        Entry(Reminder reminder, Component status, Component conditions) {
            this.reminder = reminder;
            this.status = status;
            this.details = conditions.getString();
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            Font font = minecraft.font;
            int x = left + 2;
            int right = left + width - 2;
            int messageColour = reminder.enabled() ? -1 : DISABLED_COLOUR;
            graphics.drawString(font, font.plainSubstrByWidth(reminder.message(), right - x), x, top + 2,
                    messageColour);
            int detailY = top + 3 + font.lineHeight;
            int afterStatus = graphics.drawString(font, status, x, detailY, -1) + font.width(" ");
            graphics.drawString(font, font.plainSubstrByWidth(details, Math.max(0, right - afterStatus)),
                    afterStatus, detailY, DETAIL_COLOUR);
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
            return Component.translatable("narrator.select", reminder.message());
        }
    }
}
