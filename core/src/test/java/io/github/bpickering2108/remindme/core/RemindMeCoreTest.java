package io.github.bpickering2108.remindme.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RemindMeCoreTest {

    @Test
    void modIdIsValidForNeoForge() {
        assertTrue(RemindMeCore.MOD_ID.matches("[a-z][a-z0-9_]{1,63}"));
    }

    @Test
    void startupMessageIncludesVersion() {
        assertEquals("Note to Self 1.2.3 loaded (client-side only)", RemindMeCore.startupMessage("1.2.3"));
    }

    @Test
    void startupMessageToleratesMissingVersion() {
        assertEquals("Note to Self unknown version loaded (client-side only)", RemindMeCore.startupMessage(null));
        assertEquals("Note to Self unknown version loaded (client-side only)", RemindMeCore.startupMessage("  "));
    }
}
