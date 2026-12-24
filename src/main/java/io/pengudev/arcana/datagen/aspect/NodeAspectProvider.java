package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.node.NodeAspectFile;
import io.pengudev.arcana.common.node.NodeAspectWeights;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Generates {@code arcana/node_aspects} datapack files, which weigh the aspects new aura nodes get.
 * Subclasses add entries in {@link #addWeights()}:
 *
 * <pre>{@code
 * file("vanilla")
 *         .base(ArcanaAspects.FIRE, 10)
 *         .biome(Tags.Biomes.IS_DESERT, ArcanaAspects.FIRE, 30)
 *         .type(ArcanaNodeTypes.ELDRITCH, ArcanaAspects.CHAOS, 40);
 * }</pre>
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class NodeAspectProvider implements DataProvider {

    private final PackOutput.PathProvider paths;
    private final String modId;
    private final Map<String, FileBuilder> files = new LinkedHashMap<>();

    /** @param modId the namespace to write files under */
    protected NodeAspectProvider(PackOutput output, String modId) {
        this.paths = output.createPathProvider(PackOutput.Target.DATA_PACK, NodeAspectWeights.DIRECTORY);
        this.modId = modId;
    }

    /** Adds the weights to generate, using {@link #file(String)}. */
    protected abstract void addWeights();

    /** Returns the builder for a file, creating it the first time. */
    protected FileBuilder file(String name) {
        return files.computeIfAbsent(name, n -> new FileBuilder());
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        files.clear();
        addWeights();
        List<CompletableFuture<?>> writes = new ArrayList<>();
        files.forEach((name, builder) -> {
            JsonElement json = NodeAspectFile.CODEC.encodeStart(JsonOps.INSTANCE, builder.build())
                    .getOrThrow(false, error -> {});
            writes.add(DataProvider.saveStable(cache, json, paths.json(Constants.resource(modId, name))));
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Node aspects: " + modId;
    }

    /** The weights of one file. Adding a weight twice for the same key and aspect adds them together. */
    public static final class FileBuilder {

        private final Map<Aspect, Integer> base = new LinkedHashMap<>();
        private final Map<String, Map<Aspect, Integer>> biomes = new LinkedHashMap<>();
        private final Map<ResourceLocation, Map<Aspect, Integer>> types = new LinkedHashMap<>();
        private boolean replace = false;

        /** Makes the file replace the same file from lower-priority packs. */
        public FileBuilder replace() {
            replace = true;
            return this;
        }

        /** Weighs an aspect for every node. */
        public FileBuilder base(Aspect aspect, int weight) {
            base.merge(aspect, weight, Integer::sum);
            return this;
        }

        /** Weighs an aspect for nodes in the biomes in a tag. */
        public FileBuilder biome(TagKey<Biome> tag, Aspect aspect, int weight) {
            return biome("#" + tag.location(), aspect, weight);
        }

        /** Weighs an aspect for nodes in a biome. */
        public FileBuilder biome(ResourceKey<Biome> biome, Aspect aspect, int weight) {
            return biome(biome.location().toString(), aspect, weight);
        }

        private FileBuilder biome(String key, Aspect aspect, int weight) {
            biomes.computeIfAbsent(key, k -> new LinkedHashMap<>()).merge(aspect, weight, Integer::sum);
            return this;
        }

        /** Weighs an aspect for nodes of a type. A negative weight makes it less likely. */
        public FileBuilder type(NodeType type, Aspect aspect, int weight) {
            types.computeIfAbsent(type.id(), k -> new LinkedHashMap<>()).merge(aspect, weight, Integer::sum);
            return this;
        }

        NodeAspectFile build() {
            return new NodeAspectFile(replace, base, biomes, types);
        }
    }
}
