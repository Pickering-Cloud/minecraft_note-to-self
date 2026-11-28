package io.github.bpickering2108.remindme.core.reminder;

import java.util.HashMap;
import java.util.Map;

/** Builds player snapshots for tests. Starts as an empty-handed player at 0, 64, 0 in the overworld plains. */
final class Snapshots {

    private final Map<String, Integer> items = new HashMap<>();
    private final Map<String, Integer> tags = new HashMap<>();
    private String dimension = "minecraft:overworld";
    private String biome = "minecraft:plains";
    private int xpLevel;
    private double x;
    private double y = 64;
    private double z;
    private boolean login;

    static Snapshots player() {
        return new Snapshots();
    }

    Snapshots item(String id, int count) {
        items.put(id, count);
        return this;
    }

    Snapshots tag(String id, int count) {
        tags.put(id, count);
        return this;
    }

    Snapshots dimension(String id) {
        dimension = id;
        return this;
    }

    Snapshots biome(String id) {
        biome = id;
        return this;
    }

    Snapshots xp(int level) {
        xpLevel = level;
        return this;
    }

    Snapshots at(double newX, double newY, double newZ) {
        x = newX;
        y = newY;
        z = newZ;
        return this;
    }

    Snapshots login() {
        login = true;
        return this;
    }

    PlayerSnapshot build() {
        return new PlayerSnapshot(items, tags, dimension, biome, xpLevel, x, y, z, login);
    }
}
