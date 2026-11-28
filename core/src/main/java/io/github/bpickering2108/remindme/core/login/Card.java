package io.github.bpickering2108.remindme.core.login;

import java.util.List;

/**
 * One card on the welcome-back screen, as plain data. The adapter renders every card the same
 * way (a title and a body), choosing the title and colour from the {@link Kind}, so a new kind of
 * card (for example the v2 auto-summary) needs no change to the screen layout.
 *
 * @param kind  what the card shows
 * @param text  player-written text for the body, empty if the body comes from translations
 * @param items player-written entries for list cards, otherwise empty
 */
public record Card(Kind kind, String text, List<String> items) {

    /** What a card shows. */
    public enum Kind {
        /** How to use Note to Self, shown on the first join of a new world. */
        TUTORIAL(true),
        /** A reminder that fired while the player could not see a toast, for example on joining. */
        FIRED_REMINDER(true),
        /** The current goal. */
        GOAL(true),
        /** One pinned note. */
        PINNED_NOTE(true),
        /** Every unpinned note, collapsed until the player expands it. */
        OTHER_NOTES(false);

        private final boolean worthShowing;

        Kind(boolean worthShowing) {
            this.worthShowing = worthShowing;
        }

        /**
         * True if this kind alone is a reason to open the screen when the login screen mode is
         * "only if there is something to show".
         */
        public boolean worthShowing() {
            return worthShowing;
        }
    }

    public Card {
        text = text == null ? "" : text;
        items = items == null ? List.of() : List.copyOf(items);
    }

    /** True if the card starts collapsed and can be expanded. */
    public boolean collapsible() {
        return kind == Kind.OTHER_NOTES;
    }
}
