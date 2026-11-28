package io.github.bpickering2108.remindme.core.storage;

import java.util.List;

/** The production list of migrations, oldest first. Version 1 is the first format, so it is empty. */
public final class Migrations {

    /** Every migration, oldest first. Must form an unbroken chain up to the current schema version. */
    public static final List<Migration> ALL = List.of();

    private Migrations() {
    }
}
