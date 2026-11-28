package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.client.Messages;
import io.github.bpickering2108.remindme.client.reminder.ReminderChecker;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The world's reminders, opened from the notebook. Shows each reminder's status and conditions,
 * with buttons to create, edit, delete, turn on or off and re-arm them.
 */
public final class ReminderListScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 320;
    private static final int LIST_TOP = 24;
    private static final int FOOTER_HEIGHT = 2 * BUTTON_HEIGHT + 3 * GAP;
    private static final int DELETE_PREVIEW_LENGTH = 40;
    /** How often progress is recalculated while the screen is open (once a second). */
    private static final int PROGRESS_TICKS = 20;

    private final Screen parent;
    private final NotebookSession session;
    private String selectedId;
    private WorldData shownData;
    private int ticksSinceRefresh;

    private ReminderList list;
    private Button newButton;
    private Button editButton;
    private Button deleteButton;
    private Button enableButton;
    private Button rearmButton;

    public ReminderListScreen(Screen parent, NotebookSession session) {
        super(Component.translatable("notetoself.reminders.title"));
        this.parent = parent;
        this.session = session;
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20);
        int footerTop = height - FOOTER_HEIGHT;
        list = new ReminderList(minecraft, this, width, Math.max(0, footerTop - LIST_TOP - GAP), LIST_TOP);
        addRenderableWidget(list);

        int buttonWidth = Math.max(40, (contentWidth - 2 * GAP) / 3);
        int x = (width - (3 * buttonWidth + 2 * GAP)) / 2;
        int step = buttonWidth + GAP;
        int row1 = footerTop + GAP;
        int row2 = row1 + BUTTON_HEIGHT + GAP;
        newButton = button("notetoself.reminders.new", x, row1, buttonWidth, this::newReminder);
        editButton = button("notetoself.reminders.edit", x + step, row1, buttonWidth, this::editSelected);
        deleteButton = button("notetoself.reminders.delete", x + 2 * step, row1, buttonWidth, this::deleteSelected);
        enableButton = button("notetoself.reminders.turn_off", x, row2, buttonWidth, this::toggleEnabled);
        rearmButton = button("notetoself.reminders.rearm", x + step, row2, buttonWidth, this::rearmSelected);
        rearmButton.setTooltip(Tooltip.create(Component.translatable("notetoself.reminders.rearm.tooltip")));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(x + 2 * step, row2, buttonWidth, BUTTON_HEIGHT).build());

        refresh();
    }

    private Button button(String key, int x, int y, int buttonWidth, Runnable action) {
        return addRenderableWidget(Button.builder(Component.translatable(key),
                        b -> Guard.run("managing reminders", action))
                .bounds(x, y, buttonWidth, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, 8, -1);
            int middleY = LIST_TOP + (height - FOOTER_HEIGHT - LIST_TOP) / 2 - font.lineHeight / 2;
            if (!session.canEdit()) {
                graphics.drawCenteredString(font, Messages.unavailable(session), width / 2, middleY, 0xFFFF5555);
            } else if (list.size() == 0) {
                graphics.drawCenteredString(font, Component.translatable("notetoself.reminders.empty"),
                        width / 2, middleY, 0xFFA0A0A0);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing ReminderListScreen", e);
        }
    }

    @Override
    public void tick() {
        // Reminders can fire, and progress can change, while this screen is open.
        if (list == null) {
            return;
        }
        try {
            if (session.data() != shownData) {
                refresh();
            } else if (++ticksSinceRefresh >= PROGRESS_TICKS) {
                ticksSinceRefresh = 0;
                list.updateProgress(shownData, snapshot());
            }
        } catch (RuntimeException | LinkageError e) {
            Guard.report("refreshing the reminder list", e);
        }
    }

    void onSelectionChanged() {
        ReminderList.Entry selected = list.getSelected();
        selectedId = selected == null ? null : selected.reminder.id();
        updateButtons();
    }

    void editSelected() {
        Reminder reminder = selected();
        if (reminder != null && session.canEdit()) {
            minecraft.setScreen(new ReminderEditScreen(this, session, reminder.id()));
        }
    }

    private void newReminder() {
        if (session.canEdit()) {
            minecraft.setScreen(new ReminderEditScreen(this, session, null));
        }
    }

    private void deleteSelected() {
        Reminder reminder = selected();
        if (reminder == null || !session.canEdit()) {
            return;
        }
        String id = reminder.id();
        String preview = reminder.message().length() <= DELETE_PREVIEW_LENGTH ? reminder.message()
                : reminder.message().substring(0, DELETE_PREVIEW_LENGTH) + "...";
        minecraft.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        Guard.run("deleting a reminder", () -> session.update(data -> Reminders.delete(data, id)));
                        selectedId = null;
                    }
                    minecraft.setScreen(this);
                },
                Component.translatable("notetoself.reminders.delete.title"),
                Component.translatable("notetoself.reminders.delete.message", preview),
                Component.translatable("notetoself.reminders.delete"),
                CommonComponents.GUI_CANCEL));
    }

    private void toggleEnabled() {
        Reminder reminder = selected();
        if (reminder != null) {
            session.update(data -> Reminders.setEnabled(data, reminder.id(), !reminder.enabled()));
            refresh();
        }
    }

    private void rearmSelected() {
        Reminder reminder = selected();
        if (reminder != null) {
            session.update(data -> Reminders.rearm(data, reminder.id()));
            refresh();
        }
    }

    private void refresh() {
        ticksSinceRefresh = 0;
        shownData = session.data();
        list.setReminders(shownData, selectedId, snapshot());
        updateButtons();
    }

    /** The player now, counting every tag the listed reminders use (including turned-off ones). */
    private PlayerSnapshot snapshot() {
        List<Condition> all = new ArrayList<>();
        shownData.reminders().forEach(reminder -> all.addAll(reminder.conditions()));
        return ReminderChecker.snapshotNow(minecraft, ReminderEngine.tagsIn(all));
    }

    private void updateButtons() {
        if (newButton == null) {
            return;
        }
        Reminder reminder = selected();
        boolean editable = session.canEdit();
        boolean selected = editable && reminder != null;
        newButton.active = editable;
        editButton.active = selected;
        deleteButton.active = selected;
        enableButton.active = selected;
        enableButton.setMessage(Component.translatable(reminder != null && !reminder.enabled()
                ? "notetoself.reminders.turn_on" : "notetoself.reminders.turn_off"));
        rearmButton.active = selected && Reminders.canRearm(session.data(), reminder.id());
    }

    private Reminder selected() {
        return selectedId == null ? null : Reminders.find(session.data(), selectedId);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
