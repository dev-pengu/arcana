package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectCarrier;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.TagAspects;
import io.pengudev.arcana.common.aspect.TargetAspects;
import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AspectConfig;
import io.pengudev.arcana.research.ScanTarget;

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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The aspects of every item, worked out on the server from the datapack entries and recipes, and
 * sent to clients.
 *
 * <p>
 * An item's value comes from, in order of priority:
 * <ol>
 * <li>an entry for the item itself, which replaces every tag entry;
 * <li>entries for tags the item is in: only those with the highest
 * {@linkplain AspectEntry#priority() priority} count, added together if several share it;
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
     *                from an item entry, from several tags tied on priority and added together, or from
     *                recipes. Every item with the
     *                same tag here has the same aspects.
     */
    public record Source(AspectList aspects, @Nullable TagKey<Item> tag) {}

    private static volatile Map<Item, Source> sources = Map.of();

    /** An item's own aspects, without the parts of any stack. */
    public static AspectList get(Item item) {
        Source source = sources.get(item);
        return source != null ? source.aspects() : AspectList.EMPTY;
    }

    /**
     * A stack's aspects: its item's, plus those of each of its parts, such as the potion or the
     * enchantments it carries; see {@link ScanTargets}.
     */
    public static AspectList get(ItemStack stack) {
        if (stack.getItem() instanceof AspectCarrier carrier) {
            return carrier.getAspects(stack);
        }
        AspectList aspects = get(stack.getItem());
        for (ScanTarget part : ScanTargets.parts(stack)) {
            aspects = aspects.add(TargetAspects.of(part));
        }
        return aspects;
    }

    public static Map<Item, Source> all() {
        return sources;
    }

    public static void set(Map<Item, Source> newSources) {
        sources = Collections.unmodifiableMap(new LinkedHashMap<>(newSources));
    }

    public static void resolve(RegistryAccess registryAccess) {
        long start = System.nanoTime();
        ItemAspectLoader.Entries entries = ItemAspectLoader.latest();
        Map<Item, TagAspects<TagKey<Item>>> byTag = new HashMap<>();
        entries.tags().forEach((tag, entry) -> {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                byTag.computeIfAbsent(holder.value(), item -> new TagAspects<>()).accept(tag, entry);
            }
        });
        Map<Item, AspectList> resolved = new HashMap<>();
        Map<Item, TagKey<Item>> fromOneTag = new HashMap<>();
        byTag.forEach((item, combined) -> {
            resolved.put(item, combined.aspects());
            if (combined.tag() != null) {
                fromOneTag.put(item, combined.tag());
            }
        });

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

        AspectConfig config = ConfigModules.get(AspectConfig.class);
        if (config.deriveAspectsFromRecipes && entries.recipes() != null) {
            resolved.putAll(RecipeAspectCalculator.calculate(resolved, entries.recipes(), registryAccess,
                    (float) config.recipeAspectRetention));
        }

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
