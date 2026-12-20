package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.entity.EntityAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspectFile;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Generates {@code arcana/entity_aspects} datapack files. Subclasses add entries in
 * {@link #addAspects()}. See {@link EntityAspects} for the format.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class EntityAspectProvider implements DataProvider {

    private final PackOutput.PathProvider paths;
    private final String modId;
    private final Map<String, FileBuilder> files = new LinkedHashMap<>();

    /**
     * @param modId the namespace to write files under, {@code data/<modId>/arcana/entity_aspects/}
     */
    protected EntityAspectProvider(PackOutput output, String modId) {
        this.paths = output.createPathProvider(PackOutput.Target.DATA_PACK, EntityAspects.DIRECTORY);
        this.modId = modId;
    }

    /** Adds the entries to generate, using {@link #file(String)}. */
    protected abstract void addAspects();

    /** Returns the builder for a file, creating it the first time. */
    protected FileBuilder file(String name) {
        return files.computeIfAbsent(name, n -> new FileBuilder());
    }

    /** Shorthand for a new {@link AspectStack}. Amounts should be whole: they are rounded up when loaded. */
    protected static AspectStack aspect(Aspect aspect, int amount) {
        return new AspectStack(aspect, amount);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        files.clear();
        addAspects();
        List<CompletableFuture<?>> writes = new ArrayList<>();
        files.forEach(
                (name, builder) -> {
                    JsonElement json = ItemAspectFile.CODEC
                            .encodeStart(JsonOps.INSTANCE, builder.build())
                            .getOrThrow(false, error -> {});
                    writes.add(
                            DataProvider.saveStable(cache, json, paths.json(Constants.resource(modId, name))));
                });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Entity aspects: " + modId;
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

        /** Sets a kind of entity's aspects. This replaces every tag entry for it, whatever their priority. */
        public FileBuilder entity(EntityType<?> type, AspectStack... aspects) {
            entries.put(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives every kind of entity in a tag these aspects, unless it has its own entry, at the default
         * priority of 0. See {@link #tag(TagKey, int, AspectStack...)}.
         */
        public FileBuilder tag(TagKey<EntityType<?>> tag, AspectStack... aspects) {
            entries.put("#" + tag.location(), AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives every kind of entity in a tag these aspects, unless it has its own entry. Where a kind of entity is in
         * several tags with entries, only the highest-priority ones count, added together if they tie.
         */
        public FileBuilder tag(TagKey<EntityType<?>> tag, int priority, AspectStack... aspects) {
            entries.put("#" + tag.location(), new AspectEntry(AspectList.of(aspects), priority));
            return this;
        }

        ItemAspectFile build() {
            return new ItemAspectFile(replace, entries);
        }
    }
}
