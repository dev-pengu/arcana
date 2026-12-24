package io.pengudev.arcana.common.node;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

/**
 * One {@code arcana/node_aspects} datapack file: aspect weights for every node, for nodes in biomes and for
 * nodes of a type. See {@link io.pengudev.arcana.module.NodeAPI} for the format.
 *
 * @param replace whether this file replaces the same file from lower-priority packs, rather than merging
 * @param base    weights for every node
 * @param biomes  weights for nodes in a biome, keyed by biome id or {@code #tag}
 * @param types   weights for nodes of a type, keyed by type id
 */
public record NodeAspectFile(boolean replace, Map<Aspect, Integer> base, Map<String, Map<Aspect, Integer>> biomes,
                             Map<ResourceLocation, Map<Aspect, Integer>> types) {

    public static final Codec<Map<Aspect, Integer>> WEIGHTS = Codec.unboundedMap(Aspect.CODEC, Codec.INT);

    public static final Codec<NodeAspectFile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(NodeAspectFile::replace),
            WEIGHTS.optionalFieldOf("base", Map.of()).forGetter(NodeAspectFile::base),
            Codec.unboundedMap(Codec.STRING, WEIGHTS).optionalFieldOf("biomes", Map.of())
                    .forGetter(NodeAspectFile::biomes),
            Codec.unboundedMap(ResourceLocation.CODEC, WEIGHTS).optionalFieldOf("types", Map.of())
                    .forGetter(NodeAspectFile::types))
            .apply(instance, NodeAspectFile::new));
}
