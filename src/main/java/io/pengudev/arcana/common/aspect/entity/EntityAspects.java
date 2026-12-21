package io.pengudev.arcana.common.aspect.entity;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.AspectFiles;
import io.pengudev.arcana.common.aspect.TagAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;

import com.google.gson.JsonElement;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The aspects of each kind of entity, read on the server from the {@code arcana/entity_aspects}
 * datapack files when a world loads and on {@code /reload}. The files have the same format as item
 * aspect files, keyed by entity type id, or by entity type tag when the key starts with {@code #}:
 *
 * <pre>{@code
 * {
 *   "entries": {
 *     "minecraft:zombie":     [ { "aspect": "arcana:undead", "amount": 4 } ],
 *     "#minecraft:skeletons": [ { "aspect": "arcana:undead", "amount": 2 } ]
 *   }
 * }
 * }</pre>
 *
 * An entity type's own entry replaces every tag entry. If it has none, the entries of the tags it is
 * in count by {@linkplain AspectEntry#priority() priority}: only the highest-priority ones, added
 * together if several share it. Files are merged, and amounts made whole, as {@link AspectFiles} describes.
 * The resolved values are sent to clients, as item aspects are, so they can show them.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EntityAspects extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    public static final String DIRECTORY = "arcana/entity_aspects";
    private static final FileToIdConverter FILES = FileToIdConverter.json(DIRECTORY);
    private static final String KIND = "entity aspect";

    private static volatile Map<ResourceLocation, AspectList> types = Map.of();
    private static volatile Map<TagKey<EntityType<?>>, AspectEntry> tags = Map.of();
    private static final Map<EntityType<?>, AspectList> resolved = new ConcurrentHashMap<>();

    public static AspectList get(EntityType<?> type) {
        return resolved.computeIfAbsent(type, EntityAspects::resolve);
    }

    private static AspectList resolve(EntityType<?> type) {
        AspectList own = types.get(EntityType.getKey(type));
        if (own != null) {
            return own;
        }
        TagAspects<TagKey<EntityType<?>>> combined = new TagAspects<>();
        tags.forEach((tag, entry) -> {
            if (type.is(tag)) {
                combined.accept(tag, entry);
            }
        });
        return combined.aspects();
    }

    public static Map<EntityType<?>, AspectList> all() {
        Map<EntityType<?>, AspectList> all = new LinkedHashMap<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            AspectList aspects = get(type);
            if (!aspects.isEmpty()) {
                all.put(type, aspects);
            }
        }
        return all;
    }

    public static void setSynced(Map<EntityType<?>, AspectList> synced) {
        resolved.clear();
        resolved.putAll(synced);
    }

    public static void clearResolved() {
        resolved.clear();
    }

    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return AspectFiles.read(manager, FILES, KIND);
    }

    @Override
    protected void apply(Map<ResourceLocation, List<JsonElement>> files, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, AspectList> newTypes = new LinkedHashMap<>();
        Map<TagKey<EntityType<?>>, AspectEntry> newTags = new LinkedHashMap<>();
        AspectFiles.merge(files, KIND).forEach((key, entry) -> {
            boolean isTag = key.startsWith("#");
            ResourceLocation location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (location == null) {
                ArcanaMod.log().error("Invalid key '{}' in the entity aspect files", key);
            } else if (isTag) {
                newTags.put(TagKey.create(Registries.ENTITY_TYPE, location), entry);
            } else {
                newTypes.put(location, entry.aspects());
            }
        });
        types = Map.copyOf(newTypes);
        tags = Map.copyOf(newTags);
        clearResolved();
        ArcanaMod.log().info("Loaded entity aspects: {} entity entries, {} tag entries from {} file(s)",
                newTypes.size(), newTags.size(), files.size());
    }
}
