package io.github.bpickering2108.remindme.core.model;

/**
 * One condition of a reminder. All conditions of a reminder must hold (AND) for it to fire.
 *
 * <p>Items, tags, dimensions and biomes are plain registry ID strings such as
 * {@code minecraft:diamond}. An item tag is written with a leading {@code #}, as in
 * {@code #c:gems/diamond}. IDs that no longer exist in the game (for example after a mod is
 * removed) are kept as data and simply never match.
 */
public sealed interface Condition {

    /** Player has at least {@code minCount} of an item, or of any items in a tag. */
    record Inventory(String item, int minCount) implements Condition {

        public Inventory {
            item = item == null ? "" : item;
        }

        /** True when {@link #item()} names a tag rather than a single item. */
        public boolean isTag() {
            return item.startsWith("#");
        }
    }

    /** Player is in the given dimension, for example {@code minecraft:the_nether}. */
    record Dimension(String dimension) implements Condition {

        public Dimension {
            dimension = dimension == null ? "" : dimension;
        }
    }

    /** Player is in the given biome, for example {@code minecraft:plains}. */
    record Biome(String biome) implements Condition {

        public Biome {
            biome = biome == null ? "" : biome;
        }
    }

    /** Player's experience level is at least {@code level}. */
    record XpLevel(int level) implements Condition {
    }

    /** Player is within {@code radius} blocks of the given block position in the given dimension. */
    record Proximity(String dimension, int x, int y, int z, int radius) implements Condition {

        public Proximity {
            dimension = dimension == null ? "" : dimension;
        }
    }

    /** Holds when the player joins the world. */
    record OnLogin() implements Condition {
    }

    /**
     * A condition this version does not understand, such as one written by a newer version or
     * damaged by a hand edit. Its original JSON is kept so saving never loses it. It never holds.
     *
     * @param type    the type name found in the file, may be empty
     * @param rawJson the original JSON, written back unchanged
     */
    record Unknown(String type, String rawJson) implements Condition {
    }
}
