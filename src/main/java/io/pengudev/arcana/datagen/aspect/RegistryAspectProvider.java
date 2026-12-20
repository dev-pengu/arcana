package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.AspectTables;
import io.pengudev.arcana.common.aspect.item.ItemAspectFile;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Generates aspect datapack files keyed by the ids of one registry: {@code arcana/block_aspects},
 * {@code arcana/potion_aspects} or {@code arcana/enchantment_aspects}. Subclasses pass one of
 * {@link #BLOCKS}, {@link #POTIONS} or {@link #ENCHANTMENTS} and add entries in
 * {@link #addAspects()}:
 *
 * <pre>{@code
 * file("vanilla")
 *         .entry(Blocks.NETHER_PORTAL, aspect(ArcanaAspects.NETHER, 4))
 *         .tag(BlockTags.FIRE, aspect(ArcanaAspects.FIRE, 4));
 * }</pre>
 *
 * Block files are only for blocks with no item form, such as fire or a nether portal. Blocks with
 * an item form scan as their item, so give them aspects with {@link ItemAspectProvider} instead.
 *
 * @param <T> what the registry holds
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class RegistryAspectProvider<T> implements DataProvider {

    /** Which files to write, and for what. */
    public record Kind<T>(String name, String directory, Registry<T> registry) {}

    public static final Kind<Block> BLOCKS = new Kind<>("Block", AspectTables.BLOCK_DIRECTORY,
            BuiltInRegistries.BLOCK);
    public static final Kind<Potion> POTIONS = new Kind<>("Potion", AspectTables.POTION_DIRECTORY,
            BuiltInRegistries.POTION);
    public static final Kind<Enchantment> ENCHANTMENTS = new Kind<>("Enchantment",
            AspectTables.ENCHANTMENT_DIRECTORY, BuiltInRegistries.ENCHANTMENT);

    private final Kind<T> kind;
    private final PackOutput.PathProvider paths;
    private final String modId;
    private final Map<String, FileBuilder<T>> files = new LinkedHashMap<>();

    /**
     * @param modId the namespace to write files under, {@code data/<modId>/<kind's directory>/}
     */
    protected RegistryAspectProvider(PackOutput output, String modId, Kind<T> kind) {
        this.kind = kind;
        this.paths = output.createPathProvider(PackOutput.Target.DATA_PACK, kind.directory());
        this.modId = modId;
    }

    /** Adds the entries to generate, using {@link #file(String)}. */
    protected abstract void addAspects();

    /** Returns the builder for a file, creating it the first time. */
    protected FileBuilder<T> file(String name) {
        return files.computeIfAbsent(name, n -> new FileBuilder<>(kind.registry()));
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
        files.forEach((name, builder) -> {
            JsonElement json = ItemAspectFile.CODEC.encodeStart(JsonOps.INSTANCE, builder.build())
                    .getOrThrow(false, error -> {});
            writes.add(DataProvider.saveStable(cache, json, paths.json(Constants.resource(modId, name))));
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return kind.name() + " aspects: " + modId;
    }

    /** The entries of one file. Adding the same key twice keeps the last value. */
    public static final class FileBuilder<T> {

        private final Registry<T> registry;
        private final Map<String, AspectEntry> entries = new LinkedHashMap<>();
        private boolean replace = false;

        FileBuilder(Registry<T> registry) {
            this.registry = registry;
        }

        /** Makes the file replace the same file from lower-priority datapacks. */
        public FileBuilder<T> replace() {
            this.replace = true;
            return this;
        }

        /** Sets a thing's aspects. This replaces every tag entry for it, whatever their priority. */
        public FileBuilder<T> entry(T thing, AspectStack... aspects) {
            entries.put(registry.getKey(thing).toString(), AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives everything in a tag these aspects, unless it has its own entry, at the default
         * priority of 0. See {@link #tag(TagKey, int, AspectStack...)}.
         */
        public FileBuilder<T> tag(TagKey<T> tag, AspectStack... aspects) {
            entries.put("#" + tag.location(), AspectEntry.of(AspectList.of(aspects)));
            return this;
        }

        /**
         * Gives everything in a tag these aspects, unless it has its own entry. Where a thing is in
         * several tags with entries, only the highest-priority ones count, added together if they tie.
         */
        public FileBuilder<T> tag(TagKey<T> tag, int priority, AspectStack... aspects) {
            entries.put("#" + tag.location(), new AspectEntry(AspectList.of(aspects), priority));
            return this;
        }

        ItemAspectFile build() {
            return new ItemAspectFile(replace, entries);
        }
    }
}
