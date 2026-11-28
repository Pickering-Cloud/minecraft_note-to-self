package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.KeyBindings;
import io.github.bpickering2108.remindme.core.login.Card;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * What a card looks like: a title, body paragraphs and an accent colour. Every card is drawn
 * from one of these by {@link CardListWidget}, so supporting a new {@link Card.Kind} only means
 * adding a case here.
 *
 * @param title      the card's heading
 * @param paragraphs body text, one entry per paragraph; may be empty
 * @param accent     ARGB colour for the heading and the bar down the left edge
 */
record CardView(Component title, List<Component> paragraphs, int accent) {

    private static final int GOLD = 0xFFFFAA00;
    private static final int AQUA = 0xFF55FFFF;
    private static final int GREEN = 0xFF55FF55;
    private static final int GREY = 0xFFA0A0A0;
    private static final int PURPLE = 0xFFFF55FF;

    /**
     * @param expanded whether a collapsible card is currently expanded
     */
    static CardView of(Card card, boolean expanded) {
        return switch (card.kind()) {
            case TUTORIAL -> new CardView(Component.translatable("notetoself.welcome.tutorial.title"), tutorial(), GREEN);
            case FIRED_REMINDER -> new CardView(Component.translatable("notetoself.welcome.reminder"),
                    List.of(Component.literal(card.text())), PURPLE);
            case GOAL -> new CardView(Component.translatable("notetoself.welcome.goal"),
                    List.of(Component.literal(card.text())), GOLD);
            case PINNED_NOTE -> new CardView(Component.translatable("notetoself.welcome.pinned"),
                    List.of(Component.literal(card.text())), AQUA);
            case OTHER_NOTES -> otherNotes(card, expanded);
        };
    }

    private static CardView otherNotes(Card card, boolean expanded) {
        Component title = Component.translatable("notetoself.welcome.other", card.items().size());
        if (!expanded) {
            return new CardView(title, List.of(Component.translatable("notetoself.welcome.other.hidden")), GREY);
        }
        List<Component> paragraphs = new ArrayList<>();
        for (String item : card.items()) {
            paragraphs.add(Component.literal("- " + item));
        }
        return new CardView(title, paragraphs, GREY);
    }

    private static List<Component> tutorial() {
        return List.of(
                Component.translatable("notetoself.welcome.tutorial.1"),
                Component.translatable("notetoself.welcome.tutorial.2", KeyBindings.notebookKeyName()),
                Component.translatable("notetoself.welcome.tutorial.3", KeyBindings.quickCaptureKeyName()),
                Component.translatable("notetoself.welcome.tutorial.4"));
    }
}
