package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.model.Config;
import io.github.bpickering2108.remindme.core.model.LoginScreenMode;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The player's settings in {@code config/notetoself-client.toml}, editable in game from Mods,
 * Note to Self, Config.
 */
public final class ClientConfig {

    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<LoginScreenMode> LOGIN_SCREEN;
    private static final ModConfigSpec.BooleanValue SHOW_TUTORIAL;
    private static final ModConfigSpec.IntValue TOAST_DURATION;
    private static final ModConfigSpec.IntValue CHECK_INTERVAL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        LOGIN_SCREEN = builder
                .comment("When the welcome-back screen opens on joining a world.",
                        "ALWAYS: every time. IF_CONTENT: only if there is a goal, a pinned note or the tutorial to show.",
                        "NEVER: never.")
                .defineEnum("loginScreen", Config.DEFAULT.loginScreen());
        SHOW_TUTORIAL = builder
                .comment("Show a short tutorial the first time you join each new world.")
                .define("showTutorial", Config.DEFAULT.showTutorial());
        TOAST_DURATION = builder
                .comment("How many seconds a reminder toast stays on screen.")
                .defineInRange("toastDurationSeconds", Config.DEFAULT.toastDurationSeconds(),
                        Config.MIN_TOAST_SECONDS, Config.MAX_TOAST_SECONDS);
        CHECK_INTERVAL = builder
                .comment("How often reminders are checked, in game ticks (20 ticks = 1 second).",
                        "Changes to your inventory are also checked straight away.")
                .defineInRange("checkIntervalTicks", Config.DEFAULT.checkIntervalTicks(),
                        Config.MIN_CHECK_TICKS, Config.MAX_CHECK_TICKS);
        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    /** The current settings, validated. Falls back to the defaults if the file is not loaded yet. */
    public static Config snapshot() {
        try {
            return new Config(LOGIN_SCREEN.get(), SHOW_TUTORIAL.get(), TOAST_DURATION.get(), CHECK_INTERVAL.get())
                    .validated();
        } catch (RuntimeException e) {
            return Config.DEFAULT;
        }
    }

    /** Ticks between regular reminder checks. Cheap enough to call every tick (the value is cached). */
    public static int checkIntervalTicks() {
        try {
            return Math.max(Config.MIN_CHECK_TICKS, Math.min(Config.MAX_CHECK_TICKS, CHECK_INTERVAL.get()));
        } catch (RuntimeException e) {
            return Config.DEFAULT.checkIntervalTicks();
        }
    }

    /** Seconds a reminder toast stays on screen. */
    public static int toastDurationSeconds() {
        return snapshot().toastDurationSeconds();
    }

    /** Turns the tutorial off for every world and saves the config file. */
    public static void disableTutorial() {
        Guard.run("saving the tutorial setting", () -> {
            SHOW_TUTORIAL.set(false);
            SPEC.save();
        });
    }
}
