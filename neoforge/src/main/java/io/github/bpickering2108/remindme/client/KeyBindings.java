package io.github.bpickering2108.remindme.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bpickering2108.remindme.client.screen.NotebookScreen;
import io.github.bpickering2108.remindme.client.screen.QuickCaptureScreen;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
final class KeyBindings {

    private static final String CATEGORY = "key.categories.remindme";

    static final KeyMapping OPEN_NOTEBOOK = new KeyMapping("key.remindme.notebook",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    static final KeyMapping QUICK_CAPTURE = new KeyMapping("key.remindme.quick_capture",
            KeyConflictContext.IN_GAME, KeyModifier.SHIFT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    private KeyBindings() {
    }

    static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_NOTEBOOK);
        event.register(QUICK_CAPTURE);
    }

    /** Checks for key presses once per tick. Does no work and allocates nothing when no key was pressed. */
    static void onClientTick(ClientTickEvent.Post event) {
        boolean notebook = consumeAll(OPEN_NOTEBOOK);
        boolean capture = consumeAll(QUICK_CAPTURE);
        if (!notebook && !capture) {
            return;
        }
        Guard.run("opening the notebook", () -> {
            Minecraft minecraft = Minecraft.getInstance();
            NotebookSession session = ClientState.session();
            if (session == null || minecraft.player == null || minecraft.screen != null) {
                return;
            }
            minecraft.setScreen(capture ? new QuickCaptureScreen(session) : new NotebookScreen(session));
        });
    }

    private static boolean consumeAll(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        return pressed;
    }
}
