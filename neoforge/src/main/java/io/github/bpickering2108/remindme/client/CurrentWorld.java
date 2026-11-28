package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.storage.WorldKey;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

/** Works out which world the player is in, as a storage key (rules in {@code docs/decisions.md}). */
final class CurrentWorld {

    private CurrentWorld() {
    }

    /** The key for the current world, or null if it cannot be identified. */
    static String key(Minecraft minecraft) {
        if (minecraft.hasSingleplayerServer()) {
            return singleplayerKey(minecraft.getSingleplayerServer());
        }
        ServerData server = minecraft.getCurrentServer();
        if (server != null && server.ip != null && !server.ip.isBlank()) {
            return WorldKey.multiplayer(server.ip);
        }
        return null;
    }

    private static String singleplayerKey(IntegratedServer server) {
        if (server == null) {
            return null;
        }
        // The level root is "saves/<folder>/."; normalising drops the trailing "." segment.
        Path root = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path folder = root.getFileName();
        return folder == null ? null : WorldKey.singleplayer(folder.toString());
    }
}
