package io.github.bpickering2108.remindme.core.reminder;

import java.util.Map;

/**
 * What the reminder engine needs to know about the player at one moment, as plain data. The
 * loader adapter builds it from the game; tests build it by hand.
 *
 * @param itemCounts total count per item ID (for example {@code minecraft:diamond}) across the
 *                   main inventory, hotbar, armour and offhand
 * @param tagCounts  total count of items in each item tag, keyed by tag ID without the {@code #}
 *                   (for example {@code c:gems/diamond}); only tags used by reminders need entries
 * @param dimension  the player's dimension ID, for example {@code minecraft:overworld}
 * @param biome      the biome ID at the player's position, empty if unknown
 * @param xpLevel    the player's experience level
 * @param x          the player's position
 * @param y          the player's position
 * @param z          the player's position
 * @param login      true only for the check made as the player joins the world
 */
public record PlayerSnapshot(Map<String, Integer> itemCounts, Map<String, Integer> tagCounts, String dimension,
        String biome, int xpLevel, double x, double y, double z, boolean login) {

    public PlayerSnapshot {
        itemCounts = itemCounts == null ? Map.of() : Map.copyOf(itemCounts);
        tagCounts = tagCounts == null ? Map.of() : Map.copyOf(tagCounts);
        dimension = dimension == null ? "" : dimension;
        biome = biome == null ? "" : biome;
    }

    /** How many of an item the player has; 0 if none or unknown. */
    public int itemCount(String item) {
        return itemCounts.getOrDefault(item, 0);
    }

    /** How many items of a tag the player has, by tag ID without the {@code #}; 0 if none or unknown. */
    public int tagCount(String tag) {
        return tagCounts.getOrDefault(tag, 0);
    }
}
