package io.github.bpickering2108.remindme.core.reminder;

/**
 * Normalises registry IDs the way Minecraft reads them: an ID without a namespace belongs to
 * {@code minecraft}, so {@code stick} and {@code minecraft:stick} are the same item.
 */
public final class Ids {

    private static final String DEFAULT_NAMESPACE = "minecraft:";

    private Ids() {
    }

    /**
     * Returns the full form of an ID: trimmed, with {@code minecraft:} added when there is no
     * namespace. A leading {@code #} (an item tag) is kept. Empty input stays empty.
     */
    public static String full(String id) {
        if (id == null) {
            return "";
        }
        String trimmed = id.strip();
        if (trimmed.startsWith("#")) {
            String tag = withNamespace(trimmed.substring(1).strip());
            return tag.isEmpty() ? "#" : "#" + tag;
        }
        return withNamespace(trimmed);
    }

    private static String withNamespace(String id) {
        if (id.isEmpty() || id.contains(":")) {
            return id;
        }
        return DEFAULT_NAMESPACE + id;
    }
}
