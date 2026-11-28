package io.github.bpickering2108.remindme.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorldKeyTest {

    private static final String SAFE = "[A-Za-z0-9._%-]+";

    @Test
    void singleplayerKeyUsesFolderName() {
        assertEquals("sp-MyWorld", WorldKey.singleplayer("MyWorld"));
    }

    @Test
    void singleplayerKeyEncodesUnsafeCharacters() {
        assertEquals("sp-New%20World", WorldKey.singleplayer("New World"));
        assertEquals("sp-a%2Fb%5Cc%3A", WorldKey.singleplayer("a/b\\c:"));
        assertEquals("sp-caf%C3%A9", WorldKey.singleplayer("café"));
    }

    @Test
    void similarNamesNeverCollide() {
        assertNotEquals(WorldKey.singleplayer("My World"), WorldKey.singleplayer("My_World"));
        assertNotEquals(WorldKey.singleplayer("a%20b"), WorldKey.singleplayer("a b"));
    }

    @Test
    void singleplayerAndMultiplayerNeverCollide() {
        assertNotEquals(WorldKey.singleplayer("localhost"), WorldKey.multiplayer("localhost"));
    }

    @Test
    void multiplayerKeyNormalisesAddress() {
        String expected = "mp-play.example.net";
        assertEquals(expected, WorldKey.multiplayer("play.example.net"));
        assertEquals(expected, WorldKey.multiplayer("  Play.Example.NET  "));
        assertEquals(expected, WorldKey.multiplayer("play.example.net:25565"));
        assertEquals(expected, WorldKey.multiplayer("play.example.net."));
        assertEquals(expected, WorldKey.multiplayer("play.example.net.:25565"));
    }

    @Test
    void multiplayerKeyKeepsNonDefaultPort() {
        assertEquals("mp-play.example.net%3A25570", WorldKey.multiplayer("play.example.net:25570"));
        assertNotEquals(WorldKey.multiplayer("host:25570"), WorldKey.multiplayer("host"));
    }

    @Test
    void multiplayerKeyHandlesIpv6() {
        assertEquals(WorldKey.multiplayer("[::1]"), WorldKey.multiplayer("[::1]:25565"));
        assertEquals("::1", WorldKey.normaliseAddress("::1"));
        assertEquals("[::1]:25570", WorldKey.normaliseAddress("[::1]:25570"));
    }

    @Test
    void keysAreAlwaysSafeFileNames() {
        String[] inputs = {"", "CON", "..", "a<b>c|d?e*f\"g", "世界", null};
        for (String input : inputs) {
            assertTrue(WorldKey.singleplayer(input).matches(SAFE), "singleplayer " + input);
            assertTrue(WorldKey.multiplayer(input).matches(SAFE), "multiplayer " + input);
        }
    }
}
