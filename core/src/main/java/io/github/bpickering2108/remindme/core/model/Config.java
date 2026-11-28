package io.github.bpickering2108.remindme.core.model;

/**
 * Player settings, as plain data. The loader adapter reads them from NeoForge's config system
 * and passes a validated copy to core.
 *
 * @param loginScreen          when the login screen opens
 * @param showTutorial         whether the tutorial card is shown on the first join of a new world
 * @param toastDurationSeconds how long a reminder toast stays visible
 * @param checkIntervalTicks   how often reminders are checked, in game ticks (20 per second)
 */
public record Config(LoginScreenMode loginScreen, boolean showTutorial, int toastDurationSeconds,
        int checkIntervalTicks) {

    public static final int MIN_TOAST_SECONDS = 1;
    public static final int MAX_TOAST_SECONDS = 30;
    public static final int MIN_CHECK_TICKS = 5;
    public static final int MAX_CHECK_TICKS = 200;

    /**
     * Defaults: login screen only when there is something to show, tutorial on, 5 second toasts,
     * checks once a second.
     */
    public static final Config DEFAULT = new Config(LoginScreenMode.IF_CONTENT, true, 5, 20);

    /** Returns a copy with every value in range. A missing login screen mode falls back to the default. */
    public Config validated() {
        return new Config(
                loginScreen == null ? DEFAULT.loginScreen : loginScreen,
                showTutorial,
                clamp(toastDurationSeconds, MIN_TOAST_SECONDS, MAX_TOAST_SECONDS),
                clamp(checkIntervalTicks, MIN_CHECK_TICKS, MAX_CHECK_TICKS));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
