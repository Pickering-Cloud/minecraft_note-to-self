package io.github.bpickering2108.remindme.core.model;

/**
 * How often a reminder may fire.
 *
 * @param mode            one-shot or repeating
 * @param cooldownSeconds for repeating reminders, the minimum time between firings
 */
public record FiringPolicy(Mode mode, long cooldownSeconds) {

    /** Firing modes. */
    public enum Mode {
        /** Fires once, then stays quiet until the player re-arms it. */
        ONE_SHOT,
        /** Fires each time its conditions become true, at most once per cooldown. */
        REPEATING
    }

    /** The default policy. */
    public static final FiringPolicy ONE_SHOT = new FiringPolicy(Mode.ONE_SHOT, 0);

    /** A repeating policy with the given cooldown. Negative cooldowns become zero. */
    public static FiringPolicy repeating(long cooldownSeconds) {
        return new FiringPolicy(Mode.REPEATING, Math.max(0, cooldownSeconds));
    }

    FiringPolicy normalised() {
        if (mode == null || mode == Mode.ONE_SHOT) {
            return ONE_SHOT;
        }
        return repeating(cooldownSeconds);
    }
}
