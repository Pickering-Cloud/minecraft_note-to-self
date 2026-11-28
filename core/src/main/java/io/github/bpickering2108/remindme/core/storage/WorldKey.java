package io.github.bpickering2108.remindme.core.storage;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Builds the key that identifies a world's data file. The key is used directly as the file
 * name (plus {@code .json}), so it is always safe on Windows, macOS and Linux.
 *
 * <p>Rules (see {@code docs/decisions.md}):
 * <ul>
 *   <li>Singleplayer: {@code sp-} plus the save folder name. Renaming a world in the game's Edit
 *       World screen keeps its notes, because that changes the display name, not the folder.</li>
 *   <li>Multiplayer: {@code mp-} plus the normalised server address: trimmed, lower case,
 *       trailing dot removed, default port {@code 25565} removed.</li>
 * </ul>
 * Characters outside {@code A-Z a-z 0-9 . _ -} are percent-encoded as UTF-8 bytes, so two
 * different names can never map to the same key.
 */
public final class WorldKey {

    static final String SINGLEPLAYER_PREFIX = "sp-";
    static final String MULTIPLAYER_PREFIX = "mp-";
    static final int DEFAULT_PORT = 25565;

    private WorldKey() {
    }

    /** Key for a singleplayer world, from its folder name under {@code saves/}. */
    public static String singleplayer(String saveFolderName) {
        return SINGLEPLAYER_PREFIX + encode(saveFolderName == null ? "" : saveFolderName);
    }

    /** Key for a multiplayer server, from the address the player typed. */
    public static String multiplayer(String serverAddress) {
        return MULTIPLAYER_PREFIX + encode(normaliseAddress(serverAddress));
    }

    /** Normalises a server address so trivially different spellings share one notebook. */
    static String normaliseAddress(String address) {
        if (address == null) {
            return "";
        }
        String host = address.trim().toLowerCase(Locale.ROOT);
        String port = "";
        int colon = portSeparator(host);
        if (colon >= 0) {
            port = host.substring(colon + 1);
            host = host.substring(0, colon);
        }
        while (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (port.isEmpty() || port.equals(Integer.toString(DEFAULT_PORT))) {
            return host;
        }
        return host + ":" + port;
    }

    /** Index of the colon before the port, or -1. Handles bracketed IPv6 such as {@code [::1]:25565}. */
    private static int portSeparator(String host) {
        if (host.startsWith("[")) {
            int close = host.indexOf(']');
            return (close >= 0 && close + 1 < host.length() && host.charAt(close + 1) == ':') ? close + 1 : -1;
        }
        int first = host.indexOf(':');
        // More than one colon without brackets is a bare IPv6 address with no port.
        return (first >= 0 && first == host.lastIndexOf(':')) ? first : -1;
    }

    private static String encode(String name) {
        StringBuilder out = new StringBuilder();
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if (isSafe(c)) {
                out.append((char) c);
            } else {
                out.append('%').append(String.format(Locale.ROOT, "%02X", c));
            }
        }
        return out.toString();
    }

    private static boolean isSafe(int c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                || c == '.' || c == '_' || c == '-';
    }
}
