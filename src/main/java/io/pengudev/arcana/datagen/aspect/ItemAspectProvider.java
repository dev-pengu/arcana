package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.item.ItemAspectFile;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Generates {@code arcana/item_aspects} datapack files. Subclasses add entries in
 * {@link #addAspects()}:
 *
 * <pre>{@code
 * file("vanilla")
 *         .item(Items.IRON_INGOT, aspect(ArcanaAspects.METAL, 8))
 *         .tag(ItemTags.LOGS, aspect(ArcanaAspects.TREE, 8));
 * }</pre>
 */
public abstract class ItemAspectProvider implements DataProvider {

    private final PackOutput.PathProvider paths;
    private final String modId;
    private final Map<String, FileBuilder> files = new LinkedHashMap<>();

    /**
     * @param modId the namespace to write files under, {@code data/<modId>/arcana/item_aspects/}
     */
    protected ItemAspectProvider(PackOutput output, String modId) {
        this.paths = output.createPathProvider(PackOutput.Target.DATA_PACK, ItemAspectFile.DIRECTORY);
        this.modId = modId;
    }

    /** Adds the entries to generate, using {@link #file(String)}. */
    protected abstract void addAspects();

    /** Returns the builder for a file, creating it the first time. */
    protected FileBuilder file(String name) {
        return files.computeIfAbsent(name, n -> new FileBuilder());
    }

    /** Shorthand for a new {@link AspectStack}. */
    protected static AspectStack aspect(Aspect aspect, float amount) {
        return new AspectStack(aspect, amount);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        files.clear();
        addAspects();
        List<CompletableFuture<?>> writes = new ArrayList<>();
        files.forEach((name, builder) -> {
            JsonElement json = ItemAspectFile.CODEC.encodeStart(JsonOps.INSTANCE, builder.build())
                    .getOrThrow(false, error -> {});
            writes.add(DataProvider.saveStable(cache, json,
                    paths.json(Constants.resource(modId, name))));
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Item aspects: " + modId;
    }

    /** The entries of one file. Adding the same key twice keeps the last value. */
    public static final class FileBuilder {

        private final Map<String, AspectEntry> entries = new LinkedHashMap<>();
        private boolean replace = false;

        /** Makes the file replace the same file from lower-priority datapacks. */
        public FileBuilder replace() {
            this.replace = true;
            return this;
        }

        /** Sets an item's aspects. This replaces every tag entry for the item, whatever their priority. */
        public FileBuilder item(ItemLike item, AspectStack... aspects) {
            entries.put(BuiltInRegistries.ITEM.getKey(item.asItem()).toString(),
                    AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives every item in a tag these aspects, unless it has its own entry, at the default
         * priority of 0. See {@link #tag(TagKey, int, AspectStack...)}.
         */
        public FileBuilder tag(TagKey<Item> tag, AspectStack... aspects) {
            entries.put("#" + tag.location(), AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives every item in a tag these aspects, unless it has its own entry. Where a item is in
         * several tags with entries, only the highest-priority ones count, added together if they tie.
         */
        public FileBuilder tag(TagKey<Item> tag, int priority, AspectStack... aspects) {
            entries.put("#" + tag.location(), new AspectEntry(AspectList.of(aspects), priority));
            return this;
        }

        /** Marks an item as having no aspects, so none are worked out from its recipes. */
        public FileBuilder none(ItemLike item) {
            return item(item);
        }

        ItemAspectFile build() {
            return new ItemAspectFile(replace, entries);
        }
    }
}
