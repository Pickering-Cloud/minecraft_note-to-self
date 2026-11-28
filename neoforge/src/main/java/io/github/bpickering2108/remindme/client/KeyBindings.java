package io.github.bpickering2108.remindme.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bpickering2108.remindme.client.screen.NotebookScreen;
import io.github.bpickering2108.remindme.client.screen.QuickCaptureScreen;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * The mod's keybinds: N opens the notebook, Shift+N opens quick capture. Both only work in game
 * (not while another screen is open) and can be changed in Controls. NeoForge fires the plain N
 * binding only when no modifier binding matches, so Shift+N does not also open the notebook.
 */
public final class KeyBindings {

    private static final String CATEGORY = "key.categories.notetoself";

    static final KeyMapping OPEN_NOTEBOOK = new KeyMapping("key.notetoself.notebook",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    static final KeyMapping QUICK_CAPTURE = new KeyMapping("key.notetoself.quick_capture",
            KeyConflictContext.IN_GAME, KeyModifier.SHIFT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    private KeyBindings() {
    }

    static void register(RegisterKeyMappingsEvent event) {
        Guard.run("registering keybinds", () -> {
            event.register(OPEN_NOTEBOOK);
            event.register(QUICK_CAPTURE);
        });
    }

    /** Checks for key presses once per tick. Does no work and allocates nothing when no key was pressed. */
    static void onClientTick(ClientTickEvent.Post event) {
        try {
            boolean notebook = consumeAll(OPEN_NOTEBOOK);
            boolean capture = consumeAll(QUICK_CAPTURE);
            if (!notebook && !capture) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            NotebookSession session = ClientState.session();
            if (session == null || minecraft.player == null || minecraft.screen != null) {
                return;
            }
            minecraft.setScreen(capture ? new QuickCaptureScreen(session) : new NotebookScreen(session));
        } catch (RuntimeException | LinkageError e) {
            Guard.report("opening the notebook", e);
        }
    }

    /**
     * True if a key pressed inside a screen is the notebook key, including its modifier. Screens
     * receive raw key codes, so the in-game conflict context does not apply there.
     */
    public static boolean isNotebookKey(int keyCode, int scanCode) {
        return OPEN_NOTEBOOK.matches(keyCode, scanCode)
                && OPEN_NOTEBOOK.getKeyModifier().isActive(KeyConflictContext.GUI);
    }

    /** The notebook key's display name, for example "N". */
    public static Component notebookKeyName() {
        return OPEN_NOTEBOOK.getTranslatedKeyMessage();
    }

    /** The quick capture key's display name, for example "Shift + N". */
    public static Component quickCaptureKeyName() {
        return QUICK_CAPTURE.getTranslatedKeyMessage();
    }

    private static boolean consumeAll(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        return pressed;
    }
}
