package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.reminder.Conditions;
import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The conditions of the reminder being edited, one line each, marked with whether each holds
 * right now and, for item conditions, how many the player has.
 */
final class ConditionList extends ObjectSelectionList<ConditionList.Entry> {

    private static final int ROW_HEIGHT = 16;
    private static final int MAX_ROW_WIDTH = 320;
    private static final long DOUBLE_CLICK_MS = 250;

    private final ReminderEditScreen screen;

    ConditionList(Minecraft minecraft, ReminderEditScreen screen, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.screen = screen;
    }

    /**
     * @param player the player now, for the status marks; null to leave them out
     */
    void setConditions(List<Condition> conditions, int selectedIndex, PlayerSnapshot player) {
        clearEntries();
        for (int i = 0; i < conditions.size(); i++) {
            Entry entry = new Entry(i, conditions.get(i));
            entry.setStatus(status(conditions.get(i), player));
            addEntry(entry);
        }
        Entry selected = selectedIndex >= 0 && selectedIndex < children().size() ? children().get(selectedIndex) : null;
        super.setSelected(selected);
    }

    /** Recalculates the status marks without rebuilding the rows. */
    void updateProgress(PlayerSnapshot player) {
        for (Entry entry : children()) {
            entry.setStatus(status(entry.condition, player));
        }
    }

    /** "[Met]" or "[Not yet]", plus the count for item conditions; empty for "on joining". */
    private static Component status(Condition condition, PlayerSnapshot player) {
        if (player == null || condition instanceof Condition.OnLogin) {
            return Component.empty();
        }
        if (condition instanceof Condition.Unknown) {
            return Component.translatable("notetoself.condition.never").withStyle(ChatFormatting.DARK_GRAY);
        }
        boolean met = Conditions.holds(condition, player);
        MutableComponent status = Component.translatable(met ? "notetoself.condition.met" : "notetoself.condition.not_met")
                .withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
        if (condition instanceof Condition.Inventory inventory) {
            int have = Conditions.inventoryCount(inventory, player);
            if (have >= 0) {
                status.append(Component.translatable("notetoself.condition.have", have,
                        Math.max(1, inventory.minCount())).withStyle(ChatFormatting.GRAY));
            }
        }
        return status;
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
        final Condition condition;
        private final String text;
        private Component status = Component.empty();
        private boolean hasStatus;
        private long lastClickTime;

        Entry(int index, Condition condition) {
            this.index = index;
            this.condition = condition;
            this.text = ConditionText.describe(condition).getString();
        }

        /** Text is checked once here rather than every frame. */
        void setStatus(Component newStatus) {
            status = newStatus;
            hasStatus = !newStatus.getString().isEmpty();
        }

        @Override
        public void render(GuiGraphics graphics, int rowIndex, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            try {
                Font font = minecraft.font;
                int y = top + (height - font.lineHeight) / 2;
                int x = left + 2;
                if (hasStatus) {
                    x = graphics.drawString(font, status, x, y, -1) + font.width(" ");
                }
                String shown = font.plainSubstrByWidth(text, Math.max(0, left + width - 2 - x));
                graphics.drawString(font, shown, x, y, -1);
            } catch (RuntimeException | LinkageError e) {
                // Drawing errors would otherwise crash the game.
                Guard.report("drawing ConditionList", e);
            }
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
