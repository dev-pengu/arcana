package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.AspectFiles;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;

import com.google.gson.JsonElement;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Reads the {@code arcana/item_aspects} datapack files when a world loads and on {@code /reload}.
 *
 * <p>
 * Files are merged, and amounts made whole, as {@link AspectFiles} describes.
 *
 * <p>
 * The entries can't be turned into per-item values yet, because tags are not bound until all
 * reload listeners have finished. {@link ItemAspects#resolve} does that afterwards.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ItemAspectLoader
                              extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json(ItemAspectFile.DIRECTORY);
    private static final String KIND = "item aspect";

    private static volatile Entries latest = Entries.NONE;

    private final RecipeManager recipes;

    public ItemAspectLoader(RecipeManager recipes) {
        this.recipes = recipes;
    }

    public static Entries latest() {
        return latest;
    }

    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return AspectFiles.read(manager, FILES, KIND);
    }

    @Override
    protected void apply(Map<ResourceLocation, List<JsonElement>> files, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, AspectList> items = new LinkedHashMap<>();
        Map<TagKey<Item>, AspectEntry> tags = new LinkedHashMap<>();
        AspectFiles.merge(files, KIND).forEach((key, entry) -> {
            boolean isTag = key.startsWith("#");
            ResourceLocation location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (location == null) {
                ArcanaMod.log().error("Invalid key '{}' in the item aspect files", key);
            } else if (isTag) {
                tags.put(TagKey.create(Registries.ITEM, location), entry);
            } else {
                items.put(location, entry.aspects());
            }
        });

        latest = new Entries(items, tags, recipes);
        ArcanaMod.log().info("Loaded item aspects: {} item entries, {} tag entries from {} file(s)",
                items.size(), tags.size(), files.size());
    }

    public record Entries(Map<ResourceLocation, AspectList> items, Map<TagKey<Item>, AspectEntry> tags,
                          RecipeManager recipes) {

        static final Entries NONE = new Entries(Map.of(), Map.of(), null);
    }
}
