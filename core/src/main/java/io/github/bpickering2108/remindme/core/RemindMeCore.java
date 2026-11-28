package io.github.bpickering2108.remindme.core;

/**
 * Identity constants shared by the core module and every loader adapter.
 *
 * <p>This module must not import Minecraft or loader classes. Keeping the
 * mod ID here lets the adapter and the tests agree on it without duplication.
 */
public final class RemindMeCore {

    /** The mod ID. Must match {@code mod_id} in gradle.properties. */
    public static final String MOD_ID = "notetoself";

    /** The human-readable mod name, used in log lines only. */
    public static final String MOD_NAME = "Note to Self";

    private RemindMeCore() {
    }

    /**
     * Builds the single line logged when the mod loads.
     *
     * @param version the mod version reported by the loader, may be null
     * @return a log line that never contains a null
     */
    public static String startupMessage(String version) {
        String shown = (version == null || version.isBlank()) ? "unknown version" : version;
        return MOD_NAME + " " + shown + " loaded (client-side only)";
    }
}
