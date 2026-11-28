package io.github.bpickering2108.remindme.client.reminder;

import io.github.bpickering2108.remindme.core.reminder.PlayerSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Turns the client player into a {@link PlayerSnapshot}. Counts the main inventory, hotbar,
 * armour and offhand; items inside containers such as shulker boxes or bundles are not counted.
 */
final class SnapshotBuilder {

    private SnapshotBuilder() {
    }

    /**
     * @param tags  item tag IDs (without {@code #}) that reminders use; only these are counted
     * @param login true for the check made as the player joins
     */
    static PlayerSnapshot build(LocalPlayer player, ClientLevel level, Set<String> tags, boolean login) {
        List<Counted> tagKeys = parseTags(tags);
        Map<String, Integer> items = new HashMap<>();
        Map<String, Integer> tagCounts = new HashMap<>();
        Inventory inventory = player.getInventory();
        count(inventory.items, tagKeys, items, tagCounts);
        count(inventory.armor, tagKeys, items, tagCounts);
        count(inventory.offhand, tagKeys, items, tagCounts);
        String dimension = level.dimension().location().toString();
        String biome = level.getBiome(player.blockPosition()).unwrapKey()
                .map(key -> key.location().toString()).orElse("");
        return new PlayerSnapshot(items, tagCounts, dimension, biome, player.experienceLevel,
                player.getX(), player.getY(), player.getZ(), login);
    }

    private record Counted(String id, TagKey<Item> key) {
    }

    /** Tags with invalid IDs are left out; conditions using them simply never hold. */
    private static List<Counted> parseTags(Set<String> tags) {
        List<Counted> result = new ArrayList<>(tags.size());
        for (String tag : tags) {
            ResourceLocation location = ResourceLocation.tryParse(tag);
            if (location != null) {
                result.add(new Counted(tag, TagKey.create(Registries.ITEM, location)));
            }
        }
        return result;
    }

    private static void count(List<ItemStack> stacks, List<Counted> tagKeys, Map<String, Integer> items,
            Map<String, Integer> tagCounts) {
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            int amount = stack.getCount();
            items.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), amount, Integer::sum);
            for (Counted tag : tagKeys) {
                if (stack.is(tag.key())) {
                    tagCounts.merge(tag.id(), amount, Integer::sum);
                }
            }
        }
    }
}
