package io.pengudev.arcana.common.worldgen;

import io.pengudev.arcana.node.NodeModifier;

import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;

/**
 * The settings of an {@code arcana:aura_node} configured feature, which places one node. Biomes can use
 * different configured features.
 *
 * <p>
 * The node's type is rolled in three steps. First, one node in {@code special_rarity} is special. Then a type
 * is picked from that pool by the weights the types were registered with ({@link
 * io.pengudev.arcana.node.NodeType.Generation}). Last, the biome overrides are tried in order: the first whose
 * biomes hold the node's position and whose chance succeeds turns it into its type. A node that rolled a type
 * {@linkplain io.pengudev.arcana.node.NodeType.Generation#protectedFromOverrides() protected from overrides}
 * keeps it.
 *
 * <pre>{@code
 * {
 *   "special_rarity": 60,
 *   "biome_overrides": [{"biomes": "#arcana:tainted_lands", "type": "arcana:tainted", "chance": 0.5}],
 *   "modifiers": {"normal": 75, "pale": 12, "bright": 8, "fading": 5},
 *   "aspect_count": {"type": "minecraft:uniform", "value": {"min_inclusive": 1, "max_inclusive": 3}},
 *   "max_vis": {"type": "minecraft:uniform", "value": {"min_inclusive": 15, "max_inclusive": 50}},
 *   "height": {"type": "minecraft:uniform", "value": {"min_inclusive": 0, "max_inclusive": 4}}
 * }
 * }</pre>
 *
 * @param specialRarity  a node is special one time in this many; 1 makes every node special
 * @param biomeOverrides chances for nodes in some biomes to become a given type, tried in order
 * @param modifiers      weights of the modifiers to pick from
 * @param aspectCount    how many different aspects the node gets
 * @param maxVis         the range each aspect's maximum vis is rolled in, uniformly, before the modifier
 *                       scales it
 * @param height         how far above the placement position the node floats
 */
public record AuraNodeConfiguration(int specialRarity, List<BiomeOverride> biomeOverrides,
                                    Map<NodeModifier, Integer> modifiers, IntProvider aspectCount,
                                    IntProvider maxVis, IntProvider height)
        implements FeatureConfiguration {

    public static final Codec<AuraNodeConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("special_rarity").forGetter(AuraNodeConfiguration::specialRarity),
            BiomeOverride.CODEC.listOf().optionalFieldOf("biome_overrides", List.of())
                    .forGetter(AuraNodeConfiguration::biomeOverrides),
            Codec.unboundedMap(NodeModifier.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("modifiers")
                    .forGetter(AuraNodeConfiguration::modifiers),
            IntProvider.codec(1, 16).fieldOf("aspect_count").forGetter(AuraNodeConfiguration::aspectCount),
            IntProvider.codec(1, 10000).fieldOf("max_vis").forGetter(AuraNodeConfiguration::maxVis),
            IntProvider.codec(0, 64).fieldOf("height").forGetter(AuraNodeConfiguration::height))
            .apply(instance, AuraNodeConfiguration::new));

    /**
     * A chance for a node generated in some biomes to become a given type, whatever it rolled.
     *
     * @param biomes the biomes it applies in: an id, a {@code #tag} or a list
     * @param type   the type the node becomes, by id; an unregistered type is skipped
     * @param chance the chance, from 0 to 1, e.g. 0.5 for half the nodes there
     */
    public record BiomeOverride(HolderSet<Biome> biomes, ResourceLocation type, float chance) {

        public static final Codec<BiomeOverride> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryCodecs.homogeneousList(Registries.BIOME).fieldOf("biomes").forGetter(BiomeOverride::biomes),
                ResourceLocation.CODEC.fieldOf("type").forGetter(BiomeOverride::type),
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(BiomeOverride::chance))
                .apply(instance, BiomeOverride::new));
    }
}
