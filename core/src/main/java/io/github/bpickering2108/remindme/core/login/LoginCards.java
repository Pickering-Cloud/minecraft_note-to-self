package io.github.bpickering2108.remindme.core.login;

import io.github.bpickering2108.remindme.core.model.LoginScreenMode;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.notebook.Notebook;
import java.util.ArrayList;
import java.util.List;

/** Decides which cards the welcome-back screen shows, and whether it opens at all. */
public final class LoginCards {

    private LoginCards() {
    }

    /**
     * Builds the cards in display order: tutorial, goal, pinned notes (in the player's order),
     * then one card holding every other note.
     *
     * @param tutorial true to include the tutorial card
     */
    public static List<Card> build(WorldData data, boolean tutorial) {
        List<Card> cards = new ArrayList<>();
        if (tutorial) {
            cards.add(new Card(Card.Kind.TUTORIAL, "", List.of()));
        }
        if (!data.goal().isBlank()) {
            cards.add(new Card(Card.Kind.GOAL, data.goal(), List.of()));
        }
        List<String> others = new ArrayList<>();
        for (Note note : Notebook.ordered(data)) {
            if (note.pinned()) {
                cards.add(new Card(Card.Kind.PINNED_NOTE, note.text(), List.of()));
            } else {
                others.add(note.text());
            }
        }
        if (!others.isEmpty()) {
            cards.add(new Card(Card.Kind.OTHER_NOTES, "", others));
        }
        return cards;
    }

    /** Whether the screen should open for these cards under the player's setting. */
    public static boolean shouldShow(LoginScreenMode mode, List<Card> cards) {
        if (mode == null) {
            mode = LoginScreenMode.IF_CONTENT;
        }
        return switch (mode) {
            case ALWAYS -> true;
            case NEVER -> false;
            case IF_CONTENT -> cards.stream().anyMatch(card -> card.kind().worthShowing());
        };
    }
}
