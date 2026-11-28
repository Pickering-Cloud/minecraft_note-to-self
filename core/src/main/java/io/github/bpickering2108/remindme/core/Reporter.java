package io.github.bpickering2108.remindme.core;

/**
 * Where core sends log messages. Core has no logging library of its own; the loader adapter
 * passes an implementation that writes to the loader's logger.
 */
public interface Reporter {

    /** A reporter that discards everything. */
    Reporter NONE = new Reporter() {
        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message, Throwable error) {
        }
    };

    /** Something noteworthy but expected, such as recovering a file from its backup. */
    void info(String message);

    /**
     * Something went wrong and the mod has degraded gracefully.
     *
     * @param error the cause, may be null
     */
    void warn(String message, Throwable error);
}
