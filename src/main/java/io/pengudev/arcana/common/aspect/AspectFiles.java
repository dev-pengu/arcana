package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.aspect.item.ItemAspectFile;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reading aspect datapack files: {@code arcana/item_aspects}, {@code arcana/entity_aspects} and
 * {@code arcana/block_aspects}, which share the {@link ItemAspectFile} format.
 *
 * <p>
 * The same file in several datapacks is merged from the lowest-priority pack up: a higher pack's
 * entries replace the lower packs' entries for the same keys, or the whole file if it sets
 * {@code "replace": true}. Different files are then combined in file-id order; if two files have an
 * entry for the same key, the later file wins. See {@link AspectEntry} for how entries are written
 * and how tag priorities work.
 *
 * <p>
 * Aspects become research points when scanned, and points only come whole, so every amount is
 * rounded up to a whole number as it loads, with a warning for each that wasn't.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectFiles {

    public static Map<ResourceLocation, List<JsonElement>> read(ResourceManager manager, FileToIdConverter files,
                                                                String kind) {
        Map<ResourceLocation, List<JsonElement>> read = new TreeMap<>();
        for (Map.Entry<ResourceLocation, List<Resource>> file : files.listMatchingResourceStacks(manager).entrySet()) {
            ResourceLocation id = files.fileToId(file.getKey());
            List<JsonElement> layers = new ArrayList<>();
            for (Resource resource : file.getValue()) {
                try (Reader reader = resource.openAsReader()) {
                    layers.add(JsonParser.parseReader(reader));
                } catch (Exception e) {
                    ArcanaMod.log().error("Couldn't read {} file {} from pack {}", kind, id, resource.sourcePackId(),
                            e);
                }
            }
            read.put(id, layers);
        }
        return read;
    }

    public static Map<String, AspectEntry> merge(Map<ResourceLocation, List<JsonElement>> files, String kind) {
        Map<String, AspectEntry> entries = new LinkedHashMap<>();
        files.forEach((id, layers) -> {
            Map<String, AspectEntry> merged = new LinkedHashMap<>();
            for (JsonElement layer : layers) {
                ItemAspectFile file = ItemAspectFile.CODEC.parse(JsonOps.INSTANCE, layer)
                        .resultOrPartial(error -> ArcanaMod.log().error("Invalid {} file {}: {}", kind, id, error))
                        .orElse(null);
                if (file == null) {
                    continue;
                }
                if (file.replace()) {
                    merged.clear();
                }
                merged.putAll(file.entries());
            }
            merged.forEach((key, entry) -> {
                if (!key.startsWith("#") && entry.priority() != AspectEntry.DEFAULT_PRIORITY) {
                    ArcanaMod.log().warn("The {} entry for {} in {} has a priority, which only tag entries use: " +
                            "an entry for {} itself always replaces its tag entries", kind, key, id, key);
                }
                entries.put(key, entry.withAspects(WholeAspects.roundUp(entry.aspects(),
                        "The %s entry for %s in %s".formatted(kind, key, id))));
            });
        });
        return entries;
    }
}
