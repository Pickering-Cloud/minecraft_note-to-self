package io.github.bpickering2108.remindme.client;

import io.github.bpickering2108.remindme.core.reminder.Ids;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Reads IDs from the live game: items and item tags (including every installed mod's), the
 * dimensions and biomes of the current world, and display names for them. IDs that do not exist
 * any more are shown as "unknown" rather than treated as errors.
 */
public final class GameIds {

    /**
     * Items and tags for the picker, built on first use and kept until the player leaves the world
     * or changes language. Large modpacks have tens of thousands of entries, so building them on
     * every opening of the picker would cause a noticeable pause. Main thread only.
     */
    private static List<Choice> itemsAndTagsCache;
    private static String cacheLanguage;

    private GameIds() {
    }

    /**
     * One choice in a picker. The label's text and the search text are worked out once, when the
     * choice is made, rather than on every frame or keystroke.
     *
     * @param id         the ID to store, for example {@code minecraft:diamond} or {@code #c:gems/diamond}
     * @param label      what to show
     * @param icon       an item to draw next to it, or {@link ItemStack#EMPTY}
     * @param labelText  the label as plain text
     * @param searchText ID and label in lower case, for searching
     */
    public record Choice(String id, Component label, ItemStack icon, String labelText, String searchText) {

        /** Makes a choice, working out its plain and search text. */
        public static Choice of(String id, Component label, ItemStack icon) {
            String text = label.getString();
            return new Choice(id, label, icon, text, (id + " " + text).toLowerCase(Locale.ROOT));
        }
    }

    /** Every item, then every item tag, each sorted by ID. Cached; see {@link #clearCache()}. */
    public static List<Choice> itemsAndTags() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        if (itemsAndTagsCache == null || !language.equals(cacheLanguage)) {
            itemsAndTagsCache = buildItemsAndTags();
            cacheLanguage = language;
        }
        return itemsAndTagsCache;
    }

    /**
     * Forgets the cached item and tag list. Called on joining and leaving a world, because the
     * server sends its own tags when the player joins.
     */
    public static void clearCache() {
        itemsAndTagsCache = null;
        cacheLanguage = null;
    }

    private static List<Choice> buildItemsAndTags() {
        List<Choice> choices = new ArrayList<>();
        BuiltInRegistries.ITEM.keySet().stream().sorted().forEach(id -> {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != Items.AIR) {
                choices.add(Choice.of(id.toString(), item.getDescription(), new ItemStack(item)));
            }
        });
        Component tagLabel = Component.translatable("notetoself.picker.tag");
        itemTags().forEach(tag -> choices.add(Choice.of("#" + tag.location(), tagLabel, tagIcon(tag))));
        return List.copyOf(choices);
    }

    /** Dimensions of the current world (from the server), sorted. */
    public static List<Choice> dimensions() {
        return dimensionIds().sorted().map(id -> Choice.of(id.toString(), Component.literal(id.toString()),
                ItemStack.EMPTY)).toList();
    }

    /** Biomes of the current world (from the server), sorted. */
    public static List<Choice> biomes() {
        return biomeIds().sorted().map(id -> Choice.of(id.toString(), biomeName(id.toString()), ItemStack.EMPTY))
                .toList();
    }

    /** Item IDs, for command suggestions. */
    public static Stream<ResourceLocation> itemIds() {
        return BuiltInRegistries.ITEM.keySet().stream();
    }

    /** Item tags, for command suggestions. */
    public static Stream<TagKey<Item>> itemTags() {
        return BuiltInRegistries.ITEM.getTagNames().sorted(Comparator.comparing(tag -> tag.location().toString()));
    }

    /** Dimension IDs of the current world; empty when not in a world. */
    public static Stream<ResourceLocation> dimensionIds() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? Stream.empty() : connection.levels().stream().map(key -> key.location());
    }

    /** Biome IDs of the current world; empty when not in a world. */
    public static Stream<ResourceLocation> biomeIds() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return Stream.empty();
        }
        return minecraft.level.registryAccess().registryOrThrow(Registries.BIOME).keySet().stream();
    }

    /** True if an item with this ID is installed. */
    public static boolean isItem(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null && BuiltInRegistries.ITEM.containsKey(location);
    }

    /** True if this item tag (without {@code #}) exists. */
    public static boolean isItemTag(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null
                && BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, location)).isPresent();
    }

    /** True if the current world has this dimension. */
    public static boolean isDimension(String id) {
        return dimensionIds().anyMatch(location -> location.toString().equals(id));
    }

    /** True if the current world has this biome. */
    public static boolean isBiome(String id) {
        return biomeIds().anyMatch(location -> location.toString().equals(id));
    }

    /** The item's name, or "unknown item (id)" if it is not installed. Tags are shown as written. */
    public static Component itemName(String rawId) {
        String id = Ids.full(rawId);
        if (id.startsWith("#")) {
            return Component.literal(id);
        }
        if (!isItem(id)) {
            return Component.translatable("notetoself.condition.unknown_item", id);
        }
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDescription();
    }

    /** The biome's translated name if there is one, otherwise its ID. */
    public static Component biomeName(String id) {
        ResourceLocation location = ResourceLocation.tryParse(Ids.full(id));
        if (location == null) {
            return Component.literal(id);
        }
        return Component.translatableWithFallback(Util.makeDescriptionId("biome", location), id);
    }

    /** The first item in a tag, to draw as its icon; empty if the tag has no items. */
    private static ItemStack tagIcon(TagKey<Item> tag) {
        Optional<HolderSet.Named<Item>> items = BuiltInRegistries.ITEM.getTag(tag);
        return items.flatMap(set -> set.stream().findFirst()).map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }
}
