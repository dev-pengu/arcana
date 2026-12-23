package io.pengudev.arcana.datagen.worldgen;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaDamageTypes;
import io.pengudev.arcana.common.registry.ArcanaFeatures;
import io.pengudev.arcana.common.worldgen.AuraNodeConfiguration;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.util.valueproviders.WeightedListInt;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ForgeBiomeModifiers;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class ArcanaWorldgenProvider extends DatapackBuiltinEntriesProvider {

    /** On average, one node in this many chunks. */
    private static final int NODE_RARITY = 24;

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.CONFIGURED_FEATURE, ArcanaWorldgenProvider::configuredFeatures)
            .add(Registries.PLACED_FEATURE, ArcanaWorldgenProvider::placedFeatures)
            .add(ForgeRegistries.Keys.BIOME_MODIFIERS, ArcanaWorldgenProvider::biomeModifiers)
            .add(Registries.DAMAGE_TYPE, ArcanaDamageTypes::bootstrap);

    public ArcanaWorldgenProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(Constants.MOD_ID));
    }

    private static void configuredFeatures(BootstapContext<ConfiguredFeature<?, ?>> context) {
        Map<ResourceLocation, Integer> types = new LinkedHashMap<>();
        type(types, ArcanaNodeTypes.NORMAL, 87);
        type(types, ArcanaNodeTypes.SINISTER, 5);
        type(types, ArcanaNodeTypes.HUNGRY, 3);
        type(types, ArcanaNodeTypes.TAINTED, 2);
        type(types, ArcanaNodeTypes.UNSTABLE, 1);
        Map<NodeModifier, Integer> modifiers = new LinkedHashMap<>();
        modifiers.put(NodeModifier.NORMAL, 75);
        modifiers.put(NodeModifier.PALE, 12);
        modifiers.put(NodeModifier.BRIGHT, 8);
        modifiers.put(NodeModifier.FADING, 5);
        IntProvider aspectCount = new WeightedListInt(SimpleWeightedRandomList.<IntProvider>builder()
                .add(ConstantInt.of(1), 50)
                .add(ConstantInt.of(2), 35)
                .add(ConstantInt.of(3), 15)
                .build());
        context.register(ArcanaFeatures.AURA_NODE_CONFIGURED, new ConfiguredFeature<>(ArcanaFeatures.AURA_NODE.get(),
                new AuraNodeConfiguration(types, modifiers, aspectCount, UniformInt.of(15, 50), UniformInt.of(2, 6))));
    }

    private static void placedFeatures(BootstapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> configured = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(ArcanaFeatures.AURA_NODE_PLACED, new PlacedFeature(
                configured.getOrThrow(ArcanaFeatures.AURA_NODE_CONFIGURED), List.of(
                        RarityFilter.onAverageOnceEvery(NODE_RARITY),
                        InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING),
                        BiomeFilter.biome())));
    }

    private static void biomeModifiers(BootstapContext<BiomeModifier> context) {
        context.register(ArcanaFeatures.AURA_NODES_MODIFIER, new ForgeBiomeModifiers.AddFeaturesBiomeModifier(
                context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
                HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(ArcanaFeatures.AURA_NODE_PLACED)),
                GenerationStep.Decoration.TOP_LAYER_MODIFICATION));
    }

    private static void type(Map<ResourceLocation, Integer> types, NodeType type, int weight) {
        types.put(type.id(), weight);
    }
}
