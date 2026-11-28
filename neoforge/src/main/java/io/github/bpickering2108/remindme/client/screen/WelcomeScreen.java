package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.ClientConfig;
import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.client.KeyBindings;
import io.github.bpickering2108.remindme.core.login.Card;
import io.github.bpickering2108.remindme.core.model.Reminder;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.ReminderEngine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The welcome-back screen shown on joining a world: a scrolling column of cards. Escape or Close
 * dismisses it; the notebook key (N by default) dismisses it and opens the notebook. No other key
 * does anything, so it cannot be dismissed by accident and never traps the player.
 */
public final class WelcomeScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 340;
    private static final int TITLE_Y = 10;
    private static final int LIST_TOP = 26;
    private static final int SCROLLBAR_ROOM = 10;

    private final NotebookSession session;
    private final List<Card> cards;
    private final boolean hasOtherNotes;
    private boolean hasTutorial;
    private boolean expanded;
    private CardListWidget list;

    /**
     * @param newWorld true on the first join of a world, which changes the title
     */
    public WelcomeScreen(NotebookSession session, List<Card> cards, boolean newWorld) {
        super(Component.translatable(newWorld ? "notetoself.welcome.title.new" : "notetoself.welcome.title"));
        this.session = session;
        this.cards = List.copyOf(cards);
        this.hasOtherNotes = cards.stream().anyMatch(Card::collapsible);
        this.hasTutorial = cards.stream().anyMatch(card -> card.kind() == Card.Kind.TUTORIAL);
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20 - SCROLLBAR_ROOM);
        int left = (width - contentWidth - SCROLLBAR_ROOM) / 2;
        int buttonsY = height - BUTTON_HEIGHT - GAP * 2;
        int listHeight = Math.max(BUTTON_HEIGHT, buttonsY - LIST_TOP - GAP * 2);

        list = new CardListWidget(font, left, LIST_TOP, contentWidth, listHeight, title);
        list.setCards(views());
        addRenderableWidget(list);

        List<Button> buttons = new ArrayList<>();
        buttons.add(Button.builder(Component.translatable("notetoself.welcome.open_notebook"),
                b -> Guard.run("opening the notebook", this::openNotebook)).build());
        if (hasOtherNotes) {
            buttons.add(Button.builder(Component.translatable(
                            expanded ? "notetoself.welcome.other.hide" : "notetoself.welcome.other.show"),
                    b -> Guard.run("showing other notes", this::toggleOtherNotes)).build());
        }
        if (hasTutorial) {
            buttons.add(Button.builder(Component.translatable("notetoself.welcome.tutorial.dismiss"),
                    b -> Guard.run("turning off the tutorial", this::disableTutorial)).build());
        }
        buttons.add(Button.builder(Component.translatable("notetoself.welcome.close"), b -> onClose()).build());
        layoutButtons(buttons, contentWidth, buttonsY);
    }

    private void layoutButtons(List<Button> buttons, int contentWidth, int y) {
        int count = buttons.size();
        int buttonWidth = Math.max(40, Math.min(110, (contentWidth - (count - 1) * GAP) / count));
        int x = (width - (count * buttonWidth + (count - 1) * GAP)) / 2;
        for (Button button : buttons) {
            button.setRectangle(buttonWidth, BUTTON_HEIGHT, x, y);
            addRenderableWidget(button);
            x += buttonWidth + GAP;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, TITLE_Y, -1);
            if (cards.isEmpty()) {
                graphics.drawCenteredString(font, Component.translatable("notetoself.welcome.empty"),
                        width / 2, list.getY() + list.getHeight() / 2 - font.lineHeight / 2, 0xFFA0A0A0);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing WelcomeScreen", e);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeyBindings.isNotebookKey(keyCode, scanCode)) {
            Guard.run("opening the notebook", this::openNotebook);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private List<CardView> views() {
        List<CardView> views = new ArrayList<>(cards.size());
        for (Card card : cards) {
            if (card.kind() == Card.Kind.TUTORIAL && !hasTutorial) {
                continue;
            }
            views.add(CardView.of(card, expanded));
        }
        return views;
    }

    /** Fired reminders shown here count as seen once the screen closes, however it closes. */
    @Override
    public void removed() {
        Guard.run("marking reminders as seen", () -> session.update(data -> ReminderEngine.markSeen(data,
                ReminderEngine.unseen(data).stream().map(Reminder::id).toList())));
        super.removed();
    }

    private void openNotebook() {
        minecraft.setScreen(new NotebookScreen(session));
    }

    private void toggleOtherNotes() {
        expanded = !expanded;
        rebuildWidgets();
    }

    private void disableTutorial() {
        ClientConfig.disableTutorial();
        hasTutorial = false;
        if (views().isEmpty()) {
            onClose();
        } else {
            rebuildWidgets();
        }
    }
}
