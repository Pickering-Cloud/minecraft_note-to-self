package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.RemindMeClient;
import io.github.bpickering2108.remindme.core.Reporter;

/** Sends messages from {@code core} to the loader's logger. */
public final class LoggerReporter implements Reporter {

    public static final LoggerReporter INSTANCE = new LoggerReporter();

    private LoggerReporter() {
    }

    @Override
    public void info(String message) {
        RemindMeClient.LOGGER.info(message);
    }

    @Override
    public void warn(String message, Throwable error) {
        if (error == null) {
            RemindMeClient.LOGGER.warn(message);
        } else {
            RemindMeClient.LOGGER.warn(message, error);
        }
    }
}
