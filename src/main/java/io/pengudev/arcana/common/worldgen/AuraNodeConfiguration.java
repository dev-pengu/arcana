package io.pengudev.arcana.common.worldgen;

import io.pengudev.arcana.node.NodeModifier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

/**
 * The settings of an {@code arcana:aura_node} configured feature, which places one node. Biomes can use
 * different configured features, for example one with more pure nodes for a magical forest.
 *
 * <pre>{@code
 * {
 *   "types": {"arcana:normal": 70, "arcana:sinister": 20},
 *   "modifiers": {"normal": 75, "pale": 12, "bright": 8, "fading": 5},
 *   "aspect_count": {"type": "minecraft:uniform", "value": {"min_inclusive": 1, "max_inclusive": 3}},
 *   "max_vis": {"type": "minecraft:uniform", "value": {"min_inclusive": 15, "max_inclusive": 50}},
 *   "height": {"type": "minecraft:uniform", "value": {"min_inclusive": 2, "max_inclusive": 6}}
 * }
 * }</pre>
 *
 * @param types       weights of the node types to pick from, by id; an unregistered type is skipped
 * @param modifiers   weights of the modifiers to pick from
 * @param aspectCount how many different aspects the node gets
 * @param maxVis      the range each aspect's maximum vis is rolled in, uniformly, before the modifier
 *                    scales it
 * @param height      how far above the placement position the node floats
 */
public record AuraNodeConfiguration(Map<ResourceLocation, Integer> types, Map<NodeModifier, Integer> modifiers,
                                    IntProvider aspectCount, IntProvider maxVis, IntProvider height)
        implements FeatureConfiguration {

    public static final Codec<AuraNodeConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("types")
                    .forGetter(AuraNodeConfiguration::types),
            Codec.unboundedMap(NodeModifier.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("modifiers")
                    .forGetter(AuraNodeConfiguration::modifiers),
            IntProvider.codec(1, 16).fieldOf("aspect_count").forGetter(AuraNodeConfiguration::aspectCount),
            IntProvider.codec(1, 10000).fieldOf("max_vis").forGetter(AuraNodeConfiguration::maxVis),
            IntProvider.codec(0, 64).fieldOf("height").forGetter(AuraNodeConfiguration::height))
            .apply(instance, AuraNodeConfiguration::new));
}
