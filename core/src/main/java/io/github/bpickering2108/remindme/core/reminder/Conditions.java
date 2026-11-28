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
        int have = inventoryCount(condition, player);
        return have >= 0 && have >= Math.max(1, condition.minCount());
    }

    /**
     * How many of the condition's item (or tag) the player has, or -1 if the condition names no
     * item. IDs without a namespace count as {@code minecraft:}.
     */
    public static int inventoryCount(Condition.Inventory condition, PlayerSnapshot player) {
        String item = Ids.full(condition.item());
        if (item.startsWith("#")) {
            String tag = item.substring(1);
            return tag.isEmpty() ? -1 : player.tagCount(tag);
        }
        return item.isEmpty() ? -1 : player.itemCount(item);
    }

    /**
     * How far a list of conditions is from holding. "On joining" conditions are left out, because
     * they only hold for the moment of joining; {@link Progress#total()} is 0 if nothing else is left.
     */
    public static Progress progress(List<Condition> conditions, PlayerSnapshot player) {
        int met = 0;
        int total = 0;
        if (conditions != null && player != null) {
            for (Condition condition : conditions) {
                if (condition instanceof Condition.OnLogin) {
                    continue;
                }
                total++;
                if (holds(condition, player)) {
                    met++;
                }
            }
        }
        return new Progress(met, total);
    }

    /**
     * How many conditions currently hold, out of how many can be checked.
     *
     * @param met   conditions that hold now
     * @param total conditions that can be checked (all except "on joining")
     */
    public record Progress(int met, int total) {

        /** Whole percentage of conditions met, rounded down; 0 when there is nothing to check. */
        public int percent() {
            return total == 0 ? 0 : met * 100 / total;
        }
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
        String full = Ids.full(wanted);
        return !full.isEmpty() && full.equals(Ids.full(actual));
    }
}
