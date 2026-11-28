package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.client.reminder.ReminderChecker;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.Conditions;
import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Creates or edits a reminder: its message, its conditions (all must hold) and how often it may
 * fire. Changes are kept in a draft and only saved with Save, so Cancel or Escape discards them.
 * Each condition shows whether it holds right now, and the heading shows the overall progress,
 * updated once a second.
 */
final class ReminderEditScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 320;
    private static final int MESSAGE_LABEL_Y = 22;
    private static final int MESSAGE_Y = 32;
    private static final int CONDITIONS_LABEL_Y = 58;
    private static final int LIST_TOP = 68;
    private static final int FOOTER_HEIGHT = 3 * BUTTON_HEIGHT + 4 * GAP;
    private static final int LABEL_COLOUR = 0xFFA0A0A0;
    private static final int COOLDOWN_WIDTH = 60;
    private static final int PROGRESS_TICKS = 20;

    private final Screen parent;
    private final NotebookSession session;
    private final String reminderId;
    private final boolean enabled;
    private String message;
    private final List<Condition> conditions;
    private boolean repeating;
    private long cooldownSeconds;
    private int selectedIndex = -1;
    private PlayerSnapshot player;
    private int ticksSinceProgress;

    private ConditionList list;
    private Button addButton;
    private Button editButton;
    private Button removeButton;
    private Button saveButton;

    /**
     * @param reminderId the reminder to edit, or null to create one
     */
    ReminderEditScreen(Screen parent, NotebookSession session, String reminderId) {
        super(Component.translatable(reminderId == null ? "notetoself.reminder.new" : "notetoself.reminder.edit"));
        this.parent = parent;
        this.session = session;
        Reminder existing = reminderId == null ? null : Reminders.find(session.data(), reminderId);
        this.reminderId = existing == null ? null : existing.id();
        this.enabled = existing == null || existing.enabled();
        this.message = existing == null ? "" : existing.message();
        this.conditions = existing == null ? new ArrayList<>() : new ArrayList<>(existing.conditions());
        FiringPolicy policy = existing == null ? FiringPolicy.ONE_SHOT : existing.policy();
        this.repeating = policy.mode() == FiringPolicy.Mode.REPEATING;
        this.cooldownSeconds = repeating ? policy.cooldownSeconds() : 10 * 60;
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20);
        int left = (width - contentWidth) / 2;

        EditBox messageBox = new EditBox(font, left, MESSAGE_Y, contentWidth, BUTTON_HEIGHT,
                Component.translatable("notetoself.reminder.message"));
        messageBox.setMaxLength(Reminders.MAX_MESSAGE_LENGTH);
        messageBox.setValue(message);
        messageBox.setHint(Component.translatable("notetoself.reminder.message.hint").withStyle(ChatFormatting.DARK_GRAY));
        messageBox.setResponder(value -> {
            message = value;
            updateButtons();
        });
        addRenderableWidget(messageBox);

        int footerTop = height - FOOTER_HEIGHT;
        list = new ConditionList(minecraft, this, width, Math.max(0, footerTop - LIST_TOP - GAP), LIST_TOP);
        addRenderableWidget(list);

        int third = (contentWidth - 2 * GAP) / 3;
        int row1 = footerTop + GAP;
        int row2 = row1 + BUTTON_HEIGHT + GAP;
        int row3 = row2 + BUTTON_HEIGHT + GAP;
        addButton = button("notetoself.condition.add", left, row1, third, this::addCondition);
        editButton = button("notetoself.condition.edit", left + third + GAP, row1, third, this::editCondition);
        removeButton = button("notetoself.condition.remove", left + 2 * (third + GAP), row1, third,
                this::removeCondition);

        int policyWidth = repeating ? contentWidth - COOLDOWN_WIDTH - GAP : contentWidth;
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("notetoself.reminder.policy.repeating"),
                        Component.translatable("notetoself.reminder.policy.once"))
                .withInitialValue(repeating)
                .withTooltip(value -> Tooltip.create(Component.translatable(value
                        ? "notetoself.reminder.policy.repeating.tooltip" : "notetoself.reminder.policy.once.tooltip")))
                .create(left, row2, policyWidth, BUTTON_HEIGHT, Component.translatable("notetoself.reminder.policy"),
                        (button, value) -> {
                            repeating = value;
                            rebuildWidgets();
                        }));
        if (repeating) {
            EditBox cooldown = new EditBox(font, left + contentWidth - COOLDOWN_WIDTH, row2, COOLDOWN_WIDTH,
                    BUTTON_HEIGHT, Component.translatable("notetoself.reminder.cooldown"));
            cooldown.setMaxLength(6);
            cooldown.setValue(String.valueOf(cooldownSeconds / 60));
            cooldown.setFilter(text -> text.matches("\\d{0,6}"));
            cooldown.setTooltip(Tooltip.create(Component.translatable("notetoself.reminder.cooldown.tooltip")));
            cooldown.setResponder(this::onCooldownChanged);
            addRenderableWidget(cooldown);
        }

        int half = (contentWidth - GAP) / 2;
        saveButton = button("notetoself.reminder.save", left, row3, half, this::save);
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(left + half + GAP, row3, half, BUTTON_HEIGHT).build());

        player = snapshot();
        list.setConditions(conditions, selectedIndex, player);
        setInitialFocus(messageBox);
        updateButtons();
    }

    private Button button(String key, int x, int y, int buttonWidth, Runnable action) {
        return addRenderableWidget(Button.builder(Component.translatable(key),
                        b -> Guard.run("editing a reminder", action))
                .bounds(x, y, buttonWidth, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, 8, -1);
            int left = (width - Math.min(MAX_CONTENT_WIDTH, width - 20)) / 2;
            graphics.drawString(font, Component.translatable("notetoself.reminder.message"), left, MESSAGE_LABEL_Y,
                    LABEL_COLOUR);
            graphics.drawString(font, Component.translatable("notetoself.reminder.conditions"), left, CONDITIONS_LABEL_Y,
                    LABEL_COLOUR);
            Conditions.Progress progress = player == null ? null : Conditions.progress(conditions, player);
            if (progress != null && progress.total() > 0) {
                Component text = Component.translatable("notetoself.reminder.progress", progress.met(), progress.total(),
                        progress.percent());
                int right = left + Math.min(MAX_CONTENT_WIDTH, width - 20);
                int colour = progress.met() == progress.total() ? 0xFF55FF55 : 0xFFFFFF55;
                graphics.drawString(font, text, right - font.width(text), CONDITIONS_LABEL_Y, colour);
            }
            if (conditions.isEmpty()) {
                int middleY = LIST_TOP + (height - FOOTER_HEIGHT - LIST_TOP) / 2 - font.lineHeight / 2;
                graphics.drawCenteredString(font, Component.translatable("notetoself.reminder.conditions.empty"),
                        width / 2, middleY, LABEL_COLOUR);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing ReminderEditScreen", e);
        }
    }

    @Override
    public void tick() {
        if (list == null || ++ticksSinceProgress < PROGRESS_TICKS) {
            return;
        }
        ticksSinceProgress = 0;
        try {
            player = snapshot();
            list.updateProgress(player);
        } catch (RuntimeException | LinkageError e) {
            Guard.report("updating condition progress", e);
        }
    }

    private PlayerSnapshot snapshot() {
        return ReminderChecker.snapshotNow(minecraft, ReminderEngine.tagsIn(conditions));
    }

    void onConditionSelected() {
        selectedIndex = list.selectedIndex();
        updateButtons();
    }

    void editCondition() {
        int index = selectedIndex;
        if (index < 0 || index >= conditions.size() || conditions.get(index) instanceof Condition.Unknown) {
            return;
        }
        minecraft.setScreen(new ConditionEditScreen(this, conditions.get(index), changed -> conditions.set(index,
                changed)));
    }

    private void addCondition() {
        if (conditions.size() >= Reminders.MAX_CONDITIONS) {
            return;
        }
        minecraft.setScreen(new ConditionEditScreen(this, null, added -> {
            conditions.add(added);
            selectedIndex = conditions.size() - 1;
        }));
    }

    private void removeCondition() {
        if (selectedIndex >= 0 && selectedIndex < conditions.size()) {
            conditions.remove(selectedIndex);
            selectedIndex = Math.min(selectedIndex, conditions.size() - 1);
            player = snapshot();
            list.setConditions(conditions, selectedIndex, player);
            updateButtons();
        }
    }

    private void onCooldownChanged(String text) {
        try {
            cooldownSeconds = text.isEmpty() ? 0 : Long.parseLong(text) * 60;
        } catch (NumberFormatException e) {
            cooldownSeconds = 0;
        }
    }

    private void save() {
        FiringPolicy policy = repeating ? FiringPolicy.repeating(cooldownSeconds) : FiringPolicy.ONE_SHOT;
        if (!Reminders.isValid(message, conditions) || !session.canEdit()) {
            return;
        }
        session.update(data -> Reminders.save(data, reminderId, message, conditions, policy, enabled));
        minecraft.setScreen(parent);
    }

    private void updateButtons() {
        if (saveButton == null) {
            return;
        }
        boolean selected = selectedIndex >= 0 && selectedIndex < conditions.size();
        addButton.active = conditions.size() < Reminders.MAX_CONDITIONS;
        editButton.active = selected && !(conditions.get(selectedIndex) instanceof Condition.Unknown);
        removeButton.active = selected;
        saveButton.active = session.canEdit() && Reminders.isValid(message, conditions);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
