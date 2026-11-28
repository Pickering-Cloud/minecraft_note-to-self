package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.reminder.Conditions;
import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The world's reminders: the message on the first line, the status and conditions on the second.
 * Reminders still waiting to fire show how many of their conditions hold right now, as a percentage.
 */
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

    /**
     * @param player the player now, for progress; null to leave progress out
     */
    void setReminders(WorldData data, String selectedId, PlayerSnapshot player) {
        double scroll = getScrollAmount();
        clearEntries();
        Entry selected = null;
        for (Reminder reminder : data.reminders()) {
            Entry entry = new Entry(reminder, status(data, reminder, player),
                    ConditionText.summary(reminder.conditions()));
            addEntry(entry);
            if (reminder.id().equals(selectedId)) {
                selected = entry;
            }
        }
        super.setSelected(selected);
        setScrollAmount(scroll);
    }

    /** Recalculates each row's status and progress without rebuilding the rows. */
    void updateProgress(WorldData data, PlayerSnapshot player) {
        for (Entry entry : children()) {
            entry.setStatus(status(data, entry.reminder, player));
        }
    }

    private static Component status(WorldData data, Reminder reminder, PlayerSnapshot player) {
        if (!reminder.enabled()) {
            return Component.translatable("notetoself.reminders.status.off").withStyle(ChatFormatting.DARK_GRAY);
        }
        if (Reminders.isSpent(data, reminder)) {
            return Component.translatable("notetoself.reminders.status.fired").withStyle(ChatFormatting.GREEN);
        }
        boolean repeating = reminder.policy().mode() == FiringPolicy.Mode.REPEATING;
        String key = repeating ? "notetoself.reminders.status.repeats" : "notetoself.reminders.status.waiting";
        ChatFormatting colour = repeating ? ChatFormatting.AQUA : ChatFormatting.YELLOW;
        Conditions.Progress progress = player == null ? null : Conditions.progress(reminder.conditions(), player);
        if (progress == null || progress.total() == 0) {
            return Component.translatable(key).withStyle(colour);
        }
        return Component.translatable(key + ".progress", progress.percent()).withStyle(colour);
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
        private Component status;
        private final String details;
        private long lastClickTime;
        // Text laid out for the current width and status, so drawing allocates nothing.
        // Reset when either changes (the status changes at most once a second).
        private int cachedWidth = -1;
        private String shownMessage;
        private FormattedCharSequence shownStatus;
        private String shownDetails;
        private int detailsOffset;

        Entry(Reminder reminder, Component status, Component conditions) {
            this.reminder = reminder;
            this.status = status;
            this.details = conditions.getString();
        }

        void setStatus(Component newStatus) {
            if (!newStatus.equals(status)) {
                status = newStatus;
                cachedWidth = -1;
            }
        }

        private void layOut(Font font, int available) {
            cachedWidth = available;
            shownMessage = font.plainSubstrByWidth(reminder.message(), Math.max(0, available));
            shownStatus = status.getVisualOrderText();
            detailsOffset = font.width(shownStatus) + font.width(" ");
            shownDetails = font.plainSubstrByWidth(details, Math.max(0, available - detailsOffset));
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            try {
                Font font = minecraft.font;
                int x = left + 2;
                int available = width - 4;
                if (available != cachedWidth) {
                    layOut(font, available);
                }
                int messageColour = reminder.enabled() ? -1 : DISABLED_COLOUR;
                graphics.drawString(font, shownMessage, x, top + 2, messageColour);
                int detailY = top + 3 + font.lineHeight;
                graphics.drawString(font, shownStatus, x, detailY, -1);
                graphics.drawString(font, shownDetails, x + detailsOffset, detailY, DETAIL_COLOUR);
            } catch (RuntimeException | LinkageError e) {
                // Drawing errors would otherwise crash the game.
                Guard.report("drawing ReminderList", e);
            }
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
