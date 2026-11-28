package io.github.bpickering2108.remindme.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Passes each warning on only the first time its cause key is seen, so a repeating failure
 * (for example a locked file on every save) logs once rather than flooding the log.
 */
public final class OnceReporter {

    private final Reporter sink;
    private final Set<String> seen = ConcurrentHashMap.newKeySet();

    public OnceReporter(Reporter sink) {
        this.sink = sink == null ? Reporter.NONE : sink;
    }

    /** Logs an informational message every time. */
    public void info(String message) {
        sink.info(message);
    }

    /**
     * Logs a warning unless one with the same cause key was already logged.
     *
     * @return true if the warning was logged
     */
    public boolean warnOnce(String causeKey, String message, Throwable error) {
        if (!seen.add(causeKey)) {
            return false;
        }
        sink.warn(message, error);
        return true;
    }
}
