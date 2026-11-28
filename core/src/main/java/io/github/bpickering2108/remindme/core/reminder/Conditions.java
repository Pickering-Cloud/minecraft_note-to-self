package io.github.bpickering2108.remindme.core.reminder;

import io.github.bpickering2108.remindme.core.model.Condition;
import java.util.List;

/** Decides whether conditions hold for a player snapshot. Pure functions, no state. */
public final class Conditions {

    private Conditions() {
    }

    /**
     * True when every condition holds (AND). An empty list never holds, so a reminder without
     * conditions never fires.
     */
    public static boolean allHold(List<Condition> conditions, PlayerSnapshot player) {
        if (conditions == null || conditions.isEmpty() || player == null) {
            return false;
        }
        for (Condition condition : conditions) {
            if (!holds(condition, player)) {
                return false;
            }
        }
        return true;
    }

    /** True when one condition holds. Unknown conditions and missing IDs never hold. */
    public static boolean holds(Condition condition, PlayerSnapshot player) {
        if (condition == null || player == null) {
            return false;
        }
        return switch (condition) {
            case Condition.Inventory inventory -> inventory(inventory, player);
            case Condition.Dimension dimension -> sameId(dimension.dimension(), player.dimension());
            case Condition.Biome biome -> sameId(biome.biome(), player.biome());
            case Condition.XpLevel xp -> player.xpLevel() >= xp.level();
            case Condition.Proximity proximity -> near(proximity, player);
            case Condition.OnLogin onLogin -> player.login();
            case Condition.Unknown unknown -> false;
        };
    }

    /** A count below 1 is treated as 1, so "at least 0 diamonds" still means "has a diamond". */
    private static boolean inventory(Condition.Inventory condition, PlayerSnapshot player) {
        int needed = Math.max(1, condition.minCount());
        String item = condition.item();
        if (condition.isTag()) {
            String tag = item.substring(1);
            return !tag.isEmpty() && player.tagCount(tag) >= needed;
        }
        return !item.isEmpty() && player.itemCount(item) >= needed;
    }

    /** Straight-line distance from the centre of the saved block, in the same dimension only. */
    private static boolean near(Condition.Proximity condition, PlayerSnapshot player) {
        if (condition.radius() < 0 || !sameId(condition.dimension(), player.dimension())) {
            return false;
        }
        double dx = player.x() - (condition.x() + 0.5);
        double dy = player.y() - (condition.y() + 0.5);
        double dz = player.z() - (condition.z() + 0.5);
        double radius = condition.radius();
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    private static boolean sameId(String wanted, String actual) {
        return !wanted.isEmpty() && wanted.equals(actual);
    }
}
