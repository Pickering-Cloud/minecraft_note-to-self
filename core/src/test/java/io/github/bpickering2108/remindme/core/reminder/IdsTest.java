package io.github.bpickering2108.remindme.core.reminder;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IdsTest {

    @Test
    void addsTheMinecraftNamespaceWhenMissing() {
        assertEquals("minecraft:stick", Ids.full("stick"));
        assertEquals("minecraft:stick", Ids.full("  stick "));
        assertEquals("minecraft:stick", Ids.full("minecraft:stick"));
        assertEquals("create:brass_ingot", Ids.full("create:brass_ingot"));
    }

    @Test
    void keepsTheTagMarker() {
        assertEquals("#minecraft:logs", Ids.full("#logs"));
        assertEquals("#c:gems/diamond", Ids.full("#c:gems/diamond"));
        assertEquals("#", Ids.full("#"));
    }

    @Test
    void emptyStaysEmpty() {
        assertEquals("", Ids.full(null));
        assertEquals("", Ids.full("   "));
    }
}
