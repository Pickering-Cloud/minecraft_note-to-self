package io.github.bpickering2108.remindme.core.reminder;

import static io.github.bpickering2108.remindme.core.reminder.Snapshots.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.model.Condition;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConditionsTest {

    private static final Condition THREE_DIAMONDS = new Condition.Inventory("minecraft:diamond", 3);

    @Test
    void inventoryNeedsAtLeastTheCount() {
        assertFalse(Conditions.holds(THREE_DIAMONDS, player().build()));
        assertFalse(Conditions.holds(THREE_DIAMONDS, player().item("minecraft:diamond", 2).build()));
        assertTrue(Conditions.holds(THREE_DIAMONDS, player().item("minecraft:diamond", 3).build()));
        assertTrue(Conditions.holds(THREE_DIAMONDS, player().item("minecraft:diamond", 64).build()));
        assertFalse(Conditions.holds(THREE_DIAMONDS, player().item("minecraft:emerald", 64).build()));
    }

    @Test
    void inventoryCountBelowOneMeansAtLeastOne() {
        Condition zero = new Condition.Inventory("minecraft:diamond", 0);
        assertFalse(Conditions.holds(zero, player().build()));
        assertTrue(Conditions.holds(zero, player().item("minecraft:diamond", 1).build()));
    }

    @Test
    void inventoryTagUsesTagCounts() {
        Condition gems = new Condition.Inventory("#c:gems/diamond", 2);
        assertFalse(Conditions.holds(gems, player().item("minecraft:diamond", 5).build()));
        assertFalse(Conditions.holds(gems, player().tag("c:gems/diamond", 1).build()));
        assertTrue(Conditions.holds(gems, player().tag("c:gems/diamond", 2).build()));
    }

    @Test
    void inventoryWithEmptyIdNeverHolds() {
        assertFalse(Conditions.holds(new Condition.Inventory("", 1), player().item("", 5).build()));
        assertFalse(Conditions.holds(new Condition.Inventory("#", 1), player().tag("", 5).build()));
    }

    @Test
    void unknownModItemSimplyNeverHolds() {
        assertFalse(Conditions.holds(new Condition.Inventory("removedmod:widget", 1), player().build()));
    }

    @Test
    void dimensionMatchesExactly() {
        Condition nether = new Condition.Dimension("minecraft:the_nether");
        assertFalse(Conditions.holds(nether, player().build()));
        assertTrue(Conditions.holds(nether, player().dimension("minecraft:the_nether").build()));
        assertFalse(Conditions.holds(new Condition.Dimension(""), player().dimension("").build()));
    }

    @Test
    void biomeMatchesExactly() {
        Condition desert = new Condition.Biome("minecraft:desert");
        assertFalse(Conditions.holds(desert, player().build()));
        assertTrue(Conditions.holds(desert, player().biome("minecraft:desert").build()));
        assertFalse(Conditions.holds(new Condition.Biome(""), player().biome("").build()));
    }

    @Test
    void xpLevelNeedsAtLeastTheLevel() {
        Condition thirty = new Condition.XpLevel(30);
        assertFalse(Conditions.holds(thirty, player().xp(29).build()));
        assertTrue(Conditions.holds(thirty, player().xp(30).build()));
        assertTrue(Conditions.holds(thirty, player().xp(31).build()));
    }

    @Test
    void proximityIsASphereAroundTheBlockCentre() {
        Condition base = new Condition.Proximity("minecraft:overworld", 100, 64, -50, 10);
        assertTrue(Conditions.holds(base, player().at(100.5, 64.5, -49.5).build()));
        assertTrue(Conditions.holds(base, player().at(110.5, 64.5, -49.5).build()));
        assertFalse(Conditions.holds(base, player().at(110.6, 64.5, -49.5).build()));
        // 8 across and 8 down is about 11.3 blocks away in a straight line.
        assertFalse(Conditions.holds(base, player().at(108.5, 56.5, -49.5).build()));
        assertFalse(Conditions.holds(base, player().at(100.5, 40, -49.5).build()));
    }

    @Test
    void proximityNeedsTheSameDimension() {
        Condition base = new Condition.Proximity("minecraft:overworld", 0, 64, 0, 10);
        assertFalse(Conditions.holds(base, player().dimension("minecraft:the_nether").at(0.5, 64.5, 0.5).build()));
    }

    @Test
    void proximityWithNegativeRadiusNeverHolds() {
        Condition broken = new Condition.Proximity("minecraft:overworld", 0, 64, 0, -1);
        assertFalse(Conditions.holds(broken, player().at(0.5, 64.5, 0.5).build()));
    }

    @Test
    void onLoginHoldsOnlyForTheLoginCheck() {
        Condition login = new Condition.OnLogin();
        assertFalse(Conditions.holds(login, player().build()));
        assertTrue(Conditions.holds(login, player().login().build()));
    }

    @Test
    void unknownConditionNeverHolds() {
        Condition unknown = new Condition.Unknown("future", "{\"type\":\"future\"}");
        assertFalse(Conditions.holds(unknown, player().login().xp(100).build()));
    }

    @Test
    void allHoldIsAnAnd() {
        List<Condition> conditions = List.of(THREE_DIAMONDS, new Condition.Dimension("minecraft:the_nether"));
        assertFalse(Conditions.allHold(conditions, player().item("minecraft:diamond", 3).build()));
        assertFalse(Conditions.allHold(conditions, player().dimension("minecraft:the_nether").build()));
        assertTrue(Conditions.allHold(conditions,
                player().item("minecraft:diamond", 3).dimension("minecraft:the_nether").build()));
    }

    @Test
    void emptyOrMissingInputsNeverHold() {
        assertFalse(Conditions.allHold(List.of(), player().login().build()));
        assertFalse(Conditions.allHold(null, player().build()));
        assertFalse(Conditions.allHold(List.of(new Condition.OnLogin()), null));
        assertFalse(Conditions.holds(null, player().build()));
    }

    @Test
    void snapshotCopiesItsMapsAndFillsMissingValues() {
        Map<String, Integer> items = new HashMap<>();
        items.put("minecraft:diamond", 3);
        PlayerSnapshot snapshot = new PlayerSnapshot(items, null, null, null, 0, 0, 0, 0, false);
        items.put("minecraft:diamond", 0);
        assertEquals(3, snapshot.itemCount("minecraft:diamond"));
        assertEquals(0, snapshot.tagCount("anything"));
        assertEquals("", snapshot.dimension());
        assertEquals("", snapshot.biome());
    }
}
