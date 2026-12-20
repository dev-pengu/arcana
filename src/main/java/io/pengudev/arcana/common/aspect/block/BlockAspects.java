package io.pengudev.arcana.common.aspect.block;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.AspectFiles;
import io.pengudev.arcana.common.aspect.TagAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import com.google.gson.JsonElement;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The aspects of blocks that have no item form, such as fire, water or a nether portal, read on the
 * server from the {@code arcana/block_aspects} datapack files when a world loads and on
 * {@code /reload}. The files have the same format as item aspect files, keyed by block id, or by block
 * tag when the key starts with {@code #}:
 *
 * <pre>{@code
 * {
 *   "entries": {
 *     "minecraft:nether_portal": [ { "aspect": "arcana:nether", "amount": 4 } ],
 *     "#minecraft:fire":         [ { "aspect": "arcana:fire", "amount": 4 } ]
 *   }
 * }
 * }</pre>
 *
 * <p>
 * These are only for blocks with no item form. Scanning a block that has one scans its item, which
 * gets its aspects from the item aspect files, so an entry for such a block could never be used: it
 * is ignored with a warning, and so are such blocks in a tag entry.
 *
 * <p>
 * A block's own entry replaces every tag entry. If it has none, the entries of the tags it is in
 * count by {@linkplain AspectEntry#priority() priority}: only the highest-priority ones, added
 * together if several share it. Files are merged, and amounts made whole, as {@link AspectFiles}
 * describes. The resolved values are sent to clients, as item aspects are, so they can show them.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class BlockAspects extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    public static final String DIRECTORY = "arcana/block_aspects";
    private static final FileToIdConverter FILES = FileToIdConverter.json(DIRECTORY);
    private static final String KIND = "block aspect";

    private static volatile Map<ResourceLocation, AspectList> blocks = Map.of();
    private static volatile Map<TagKey<Block>, AspectEntry> tags = Map.of();
    private static volatile Map<Block, AspectList> resolved = Map.of();

    public static AspectList get(Block block) {
        return resolved.getOrDefault(block, AspectList.EMPTY);
    }

    public static Map<Block, AspectList> all() {
        return resolved;
    }

    public static void setSynced(Map<Block, AspectList> synced) {
        resolved = Collections.unmodifiableMap(new LinkedHashMap<>(synced));
    }

    public static boolean hasItemForm(Block block) {
        return block.asItem() != Items.AIR;
    }

    public static void resolve() {
        Map<Block, TagAspects<TagKey<Block>>> byTag = new HashMap<>();
        tags.forEach((tag, entry) -> {
            int withItems = 0;
            for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                Block block = holder.value();
                if (hasItemForm(block)) {
                    withItems++;
                } else {
                    byTag.computeIfAbsent(block, b -> new TagAspects<>()).accept(tag, entry);
                }
            }
            if (withItems > 0) {
                ArcanaMod.log()
                        .warn("The block aspect entry for #{} is ignored for {} block(s) in the tag that " +
                                "have an item form: they scan as their item, so use the item aspect files for them",
                                tag.location(), withItems);
            }
        });
        Map<Block, AspectList> values = new HashMap<>();
        byTag.forEach((block, combined) -> values.put(block, combined.aspects()));

        blocks.forEach((id, aspects) -> {
            var block = BuiltInRegistries.BLOCK.getOptional(id);
            if (block.isEmpty()) {
                ArcanaMod.log().debug("Block aspect entry for {}, which isn't installed", id);
            } else if (hasItemForm(block.get())) {
                ArcanaMod.log().warn("The block aspect entry for {} is ignored: the block has an item form, so it " +
                        "scans as its item. Use the item aspect files for it", id);
            } else {
                values.put(block.get(), aspects);
            }
        });

        Map<Block, AspectList> ordered = new LinkedHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            AspectList aspects = values.get(block);
            if (aspects != null && !aspects.isEmpty()) {
                ordered.put(block, aspects);
            }
        }
        resolved = Collections.unmodifiableMap(ordered);
        ArcanaMod.log().info("Resolved aspects for {} block(s) with no item form", ordered.size());
    }

    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return AspectFiles.read(manager, FILES, KIND);
    }

    @Override
    protected void apply(Map<ResourceLocation, List<JsonElement>> files, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, AspectList> newBlocks = new LinkedHashMap<>();
        Map<TagKey<Block>, AspectEntry> newTags = new LinkedHashMap<>();
        AspectFiles.merge(files, KIND).forEach((key, entry) -> {
            boolean isTag = key.startsWith("#");
            ResourceLocation location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (location == null) {
                ArcanaMod.log().error("Invalid key '{}' in the block aspect files", key);
            } else if (isTag) {
                newTags.put(TagKey.create(Registries.BLOCK, location), entry);
            } else {
                newBlocks.put(location, entry.aspects());
            }
        });
        blocks = Map.copyOf(newBlocks);
        tags = Collections.unmodifiableMap(newTags);
        ArcanaMod.log().info("Loaded block aspects: {} block entries, {} tag entries from {} file(s)",
                newBlocks.size(), newTags.size(), files.size());
    }
}
