package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads the {@code arcana/item_aspects} datapack files when a world loads and on {@code /reload}.
 *
 * <p>
 * The same file in several datapacks is merged from the lowest-priority pack up: a higher pack's
 * entries replace the lower packs' entries for the same keys, or the whole file if it sets
 * {@code "replace": true}. Different files are then combined in file-id order; if two files have an
 * entry for the same key, the later file wins.
 *
 * <p>
 * The entries can't be turned into per-item values yet, because tags are not bound until all
 * reload listeners have finished. {@link ItemAspects#resolve} does that afterwards.
 */
public class ItemAspectLoader
                              extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json(ItemAspectFile.DIRECTORY);

    /** The entries from the last load. */
    private static volatile Entries latest = Entries.NONE;

    private final RecipeManager recipes;

    /**
     * @param recipes the recipe manager being loaded in the same reload, used later to work out the
     *                aspects of items without an entry
     */
    public ItemAspectLoader(RecipeManager recipes) {
        this.recipes = recipes;
    }

    /** Returns the entries from the last load. */
    public static Entries latest() {
        return latest;
    }

    /** Reads every pack's copy of every file. Runs off the main thread. */
    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, List<JsonElement>> files = new TreeMap<>();
        for (Map.Entry<ResourceLocation, List<Resource>> file : FILES.listMatchingResourceStacks(manager).entrySet()) {
            ResourceLocation id = FILES.fileToId(file.getKey());
            List<JsonElement> layers = new ArrayList<>();
            for (Resource resource : file.getValue()) {
                try (Reader reader = resource.openAsReader()) {
                    layers.add(JsonParser.parseReader(reader));
                } catch (Exception e) {
                    ArcanaMod.log().error("Couldn't read item aspect file {} from pack {}", id,
                            resource.sourcePackId(), e);
                }
            }
            files.put(id, layers);
        }
        return files;
    }

    /** Parses and merges the files. Runs on the main thread. */
    @Override
    protected void apply(Map<ResourceLocation, List<JsonElement>> files, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, AspectList> items = new LinkedHashMap<>();
        Map<TagKey<Item>, AspectList> tags = new LinkedHashMap<>();

        files.forEach((id, layers) -> {
            Map<String, AspectList> merged = new LinkedHashMap<>();
            for (JsonElement layer : layers) {
                ItemAspectFile file = ItemAspectFile.CODEC.parse(JsonOps.INSTANCE, layer)
                        .resultOrPartial(error -> ArcanaMod.log().error("Invalid item aspect file {}: {}", id, error))
                        .orElse(null);
                if (file == null) {
                    continue;
                }
                if (file.replace()) {
                    merged.clear();
                }
                merged.putAll(file.entries());
            }

            merged.forEach((key, aspects) -> {
                boolean isTag = key.startsWith("#");
                ResourceLocation location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
                if (location == null) {
                    ArcanaMod.log().error("Invalid key '{}' in item aspect file {}", key, id);
                } else if (isTag) {
                    tags.put(TagKey.create(Registries.ITEM, location), aspects);
                } else {
                    items.put(location, aspects);
                }
            });
        });

        latest = new Entries(items, tags, recipes);
        ArcanaMod.log().info("Loaded item aspects: {} item entries, {} tag entries from {} file(s)",
                items.size(), tags.size(), files.size());
    }

    /**
     * The merged entries from one load.
     *
     * @param items   aspects by item id; items that aren't installed are skipped when resolving
     * @param tags    aspects by item tag
     * @param recipes the recipes loaded alongside them, or {@code null} before the first load
     */
    public record Entries(Map<ResourceLocation, AspectList> items, Map<TagKey<Item>, AspectList> tags,
                          RecipeManager recipes) {

        static final Entries NONE = new Entries(Map.of(), Map.of(), null);
    }
}
