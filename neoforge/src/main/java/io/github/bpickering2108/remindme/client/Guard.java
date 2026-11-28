package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.OnceReporter;

/**
 * Runs mod code at the boundary with the game (event handlers, button presses, commands) so an
 * error is logged once per cause and the game carries on.
 */
public final class Guard {

    private static final OnceReporter REPORTER = new OnceReporter(LoggerReporter.INSTANCE);

    private Guard() {
    }

    /**
     * Runs an action, catching any error.
     *
     * @param what short description for the log, for example "opening the notebook"
     * @return true if the action completed without error
     */
    public static boolean run(String what, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException | LinkageError e) {
            // LinkageError covers API mismatches such as NoSuchMethodError in an unexpected environment.
            report(what, e);
            return false;
        }
    }

    /**
     * Logs an error caught by the caller, once per cause. For per-tick handlers, which catch
     * errors themselves so that the normal path allocates nothing (no lambda per tick).
     */
    public static void report(String what, Throwable error) {
        REPORTER.warnOnce(what + ":" + error.getClass().getName(),
                "Note to Self hit an error while " + what + " and skipped it", error);
    }
}
