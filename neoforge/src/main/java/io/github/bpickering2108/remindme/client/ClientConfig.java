package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.model.Config;
import io.github.bpickering2108.remindme.core.model.LoginScreenMode;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The player's settings in {@code config/remindme-client.toml}, editable in game from Mods,
 * Remind Me!, Config. Only settings that are already used are listed; the reminder settings in
 * {@link Config} are added when reminders arrive (M4 and M5).
 */
public final class ClientConfig {

    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<LoginScreenMode> LOGIN_SCREEN;
    private static final ModConfigSpec.BooleanValue SHOW_TUTORIAL;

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
        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    /** The current settings, validated. Falls back to the defaults if the file is not loaded yet. */
    public static Config snapshot() {
        try {
            return new Config(LOGIN_SCREEN.get(), SHOW_TUTORIAL.get(),
                    Config.DEFAULT.toastDurationSeconds(), Config.DEFAULT.checkIntervalTicks()).validated();
        } catch (RuntimeException e) {
            return Config.DEFAULT;
        }
    }

    /** Turns the tutorial off for every world and saves the config file. */
    public static void disableTutorial() {
        Guard.run("saving the tutorial setting", () -> {
            SHOW_TUTORIAL.set(false);
            SPEC.save();
        });
    }
}
