package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;

import com.google.gson.JsonElement;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The aspects of the things in one registry, read on the server from a folder of aspect datapack
 * files when a world loads and on {@code /reload}, worked out once tags are bound, and sent to
 * clients. The files have the same format as item aspect files, keyed by id, or by tag when the key
 * starts with {@code #}.
 *
 * <p>
 * A thing's own entry replaces every tag entry. If it has none, the entries of the tags it is in count
 * by {@linkplain AspectEntry#priority() priority}: only the highest-priority ones, added together if
 * several share it. Files are merged, and amounts made whole, as {@link AspectFiles} describes.
 *
 * <p>
 * See {@link AspectTables} for the tables there are.
 *
 * @param <T> what the registry holds
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class RegistryAspects<T> extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    private final ResourceLocation id;
    private final String kind;
    private final Registry<T> registry;
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final FileToIdConverter files;
    private final @Nullable Predicate<T> excluded;
    private final String excludedReason;

    private volatile Map<ResourceLocation, AspectList> own = Map.of();
    private volatile Map<TagKey<T>, AspectEntry> tags = Map.of();
    private volatile Map<T, AspectList> resolved = Map.of();

    /**
     * @param id             names the table in sync packets
     * @param kind           what the files are called in log messages, e.g. {@code "block aspect"}
     * @param directory      the folder under {@code data/<namespace>/} the files are read from
     * @param excluded       things that entries are ignored for, with a warning, or {@code null}
     * @param excludedReason why they are ignored, for the warning
     */
    RegistryAspects(ResourceLocation id, String kind, String directory, Registry<T> registry,
                    ResourceKey<? extends Registry<T>> registryKey, @Nullable Predicate<T> excluded,
                    String excludedReason) {
        this.id = id;
        this.kind = kind;
        this.registry = registry;
        this.registryKey = registryKey;
        this.files = FileToIdConverter.json(directory);
        this.excluded = excluded;
        this.excludedReason = excludedReason;
    }

    public ResourceLocation id() {
        return id;
    }

    public Registry<T> registry() {
        return registry;
    }

    public AspectList get(T thing) {
        return resolved.getOrDefault(thing, AspectList.EMPTY);
    }

    public Map<T, AspectList> all() {
        return resolved;
    }

    public Map<ResourceLocation, AspectList> allById() {
        Map<ResourceLocation, AspectList> byId = new LinkedHashMap<>();
        resolved.forEach((thing, aspects) -> byId.put(registry.getKey(thing), aspects));
        return byId;
    }

    public void setSynced(Map<ResourceLocation, AspectList> synced) {
        Map<T, AspectList> values = new LinkedHashMap<>();
        synced.forEach((key, aspects) -> registry.getOptional(key).ifPresent(thing -> values.put(thing, aspects)));
        resolved = Collections.unmodifiableMap(values);
    }

    public void resolve() {
        Map<T, TagAspects<TagKey<T>>> byTag = new HashMap<>();
        tags.forEach((tag, entry) -> {
            int skipped = 0;
            for (Holder<T> holder : registry.getTagOrEmpty(tag)) {
                T thing = holder.value();
                if (excluded != null && excluded.test(thing)) {
                    skipped++;
                } else {
                    byTag.computeIfAbsent(thing, t -> new TagAspects<>()).accept(tag, entry);
                }
            }
            if (skipped > 0) {
                ArcanaMod.log().warn("The {} entry for #{} is ignored for {} of the things in the tag: {}", kind,
                        tag.location(), skipped, excludedReason);
            }
        });
        Map<T, AspectList> values = new HashMap<>();
        byTag.forEach((thing, combined) -> values.put(thing, combined.aspects()));

        own.forEach((key, aspects) -> {
            var thing = registry.getOptional(key);
            if (thing.isEmpty()) {
                ArcanaMod.log().debug("{} entry for {}, which isn't installed", kind, key);
            } else if (excluded != null && excluded.test(thing.get())) {
                ArcanaMod.log().warn("The {} entry for {} is ignored: {}", kind, key, excludedReason);
            } else {
                values.put(thing.get(), aspects);
            }
        });

        Map<T, AspectList> ordered = new LinkedHashMap<>();
        for (T thing : registry) {
            AspectList aspects = values.get(thing);
            if (aspects != null && !aspects.isEmpty()) {
                ordered.put(thing, aspects);
            }
        }
        resolved = Collections.unmodifiableMap(ordered);
        ArcanaMod.log().info("Resolved {}s for {} thing(s)", kind, ordered.size());
    }

    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return AspectFiles.read(manager, files, kind);
    }

    @Override
    protected void apply(Map<ResourceLocation, List<JsonElement>> read, ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, AspectList> newOwn = new LinkedHashMap<>();
        Map<TagKey<T>, AspectEntry> newTags = new LinkedHashMap<>();
        AspectFiles.merge(read, kind).forEach((key, entry) -> {
            boolean isTag = key.startsWith("#");
            ResourceLocation location = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (location == null) {
                ArcanaMod.log().error("Invalid key '{}' in the {} files", key, kind);
            } else if (isTag) {
                newTags.put(TagKey.create(registryKey, location), entry);
            } else {
                newOwn.put(location, entry.aspects());
            }
        });
        own = Map.copyOf(newOwn);
        tags = Collections.unmodifiableMap(newTags);
        ArcanaMod.log().info("Loaded {}s: {} entries, {} tag entries from {} file(s)", kind, newOwn.size(),
                newTags.size(), read.size());
    }
}
