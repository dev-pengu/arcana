package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AspectConfig;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The aspects of every item, worked out on the server from the datapack entries and recipes, and
 * sent to clients.
 *
 * <p>
 * An item's value comes from, in order of priority:
 * <ol>
 * <li>an entry for the item itself;
 * <li>entries for tags the item is in, added together if there are several;
 * <li>the recipes that make it, if {@link AspectConfig#deriveAspectsFromRecipes} is on.
 * </ol>
 *
 * <p>
 * In single player the server and the client share this class. They work out the same values,
 * so whichever stored them last doesn't matter.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ItemAspects {

    /**
     * An item's aspects and where they came from.
     *
     * @param aspects the item's aspects
     * @param tag     the tag whose entry gave the item exactly these aspects, or {@code null} if they came
     *                from an item entry, from several tags added together, or from recipes. Every item with the
     *                same tag here has the same aspects.
     */
    public record Source(AspectList aspects, @Nullable TagKey<Item> tag) {}

    /** The current values; only items with at least one aspect. Replaced, never changed. */
    private static volatile Map<Item, Source> sources = Map.of();

    /** Returns the aspects of an item, or {@link AspectList#EMPTY} if it has none. */
    public static AspectList get(ItemStack stack) {
        Source source = sources.get(stack.getItem());
        return source != null ? source.aspects() : AspectList.EMPTY;
    }

    /** Returns every item with aspects, with its aspects and where they came from, in registry order. */
    public static Map<Item, Source> all() {
        return sources;
    }

    /** Replaces all values, e.g. with the ones a client received from the server. */
    public static void set(Map<Item, Source> newSources) {
        sources = Collections.unmodifiableMap(new LinkedHashMap<>(newSources));
    }

    /**
     * Works out every item's aspects from the last loaded entries. Call on the server once tags are
     * bound.
     */
    public static void resolve(RegistryAccess registryAccess) {
        long start = System.nanoTime();
        ItemAspectLoader.Entries entries = ItemAspectLoader.latest();
        Map<Item, AspectList> resolved = new HashMap<>();

        // Tag entries, added together when an item is in several tags
        Map<Item, TagKey<Item>> fromOneTag = new HashMap<>();
        Set<Item> fromSeveralTags = new HashSet<>();
        entries.tags().forEach((tag, aspects) -> {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                Item item = holder.value();
                if (resolved.containsKey(item)) {
                    fromSeveralTags.add(item);
                } else {
                    fromOneTag.put(item, tag);
                }
                resolved.merge(item, aspects, AspectList::add);
            }
        });
        fromSeveralTags.forEach(fromOneTag::remove);

        // Item entries override tag entries
        int missing = 0;
        for (var entry : entries.items().entrySet()) {
            var item = BuiltInRegistries.ITEM.getOptional(entry.getKey());
            if (item.isPresent()) {
                resolved.put(item.get(), entry.getValue());
                fromOneTag.remove(item.get());
            } else {
                missing++;
                ArcanaMod.log().debug("Item aspect entry for {}, which isn't installed", entry.getKey());
            }
        }

        // Recipes fill in the rest
        AspectConfig config = ConfigModules.get(AspectConfig.class);
        if (config.deriveAspectsFromRecipes && entries.recipes() != null) {
            resolved.putAll(RecipeAspectCalculator.calculate(resolved, entries.recipes(), registryAccess,
                    (float) config.recipeAspectRetention));
        }

        // Empty lists only mattered as "known"; keep items in registry order for a stable sync
        Map<Item, Source> ordered = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            AspectList aspects = resolved.get(item);
            if (aspects != null && !aspects.isEmpty()) {
                ordered.put(item, new Source(aspects, fromOneTag.get(item)));
            }
        }
        set(ordered);

        ArcanaMod.log().info("Resolved aspects for {} item(s) in {} ms{}", ordered.size(),
                (System.nanoTime() - start) / 1_000_000,
                missing > 0 ? " (skipped " + missing + " entries for items that aren't installed)" : "");
    }
}
