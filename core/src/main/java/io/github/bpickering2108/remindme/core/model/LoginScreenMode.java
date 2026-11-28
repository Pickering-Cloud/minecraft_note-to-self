package io.github.bpickering2108.remindme.core.model;

/** When the welcome-back screen opens on joining a world. */
public enum LoginScreenMode {
    /** Every time. */
    ALWAYS,
    /** Only if there is a goal, a pinned note or a fired reminder to show. */
    IF_CONTENT,
    /** Never. */
    NEVER
}
