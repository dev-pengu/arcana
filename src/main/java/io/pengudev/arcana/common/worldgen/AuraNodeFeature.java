package io.pengudev.arcana.common.worldgen;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeApiImpl;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Places one aura node, floating {@linkplain AuraNodeConfiguration#height() some way} above the position the
 * placed feature chose, with a random type, modifier and aspects. The type is rolled as {@link
 * AuraNodeConfiguration} describes. The aspects come from the
 * {@code arcana/node_aspects} weights for the biome there and the type. Places nothing unless the spot is air or a
 * plant in {@code #arcana:node_replaceable}, which the
 * node replaces.
 */
public class AuraNodeFeature extends Feature<AuraNodeConfiguration> {

    public AuraNodeFeature() {
        super(AuraNodeConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<AuraNodeConfiguration> context) {
        AuraNodeConfiguration config = context.config();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos pos = context.origin().above(config.height().sample(random));
        if (level.isOutsideBuildHeight(pos) || !canReplace(level, pos)) {
            return false;
        }
        Holder<Biome> biome = level.getBiome(pos);
        NodeType type = pickType(config, biome, random);
        if (type == null || config.modifiers().isEmpty()) {
            return false;
        }
        NodeModifier modifier = NodeApiImpl.pick(config.modifiers(), random);
        AspectList aspects = NodeApiImpl.INSTANCE.rollAspects(biome, type, modifier,
                config.aspectCount().sample(random), config.maxVis().getMinValue(), config.maxVis().getMaxValue(),
                random);
        if (aspects.isEmpty()) {
            return false;
        }
        clearPlant(level, pos);
        return NodeApiImpl.INSTANCE.placeNode(level, pos, type, modifier, aspects) != null;
    }

    /** Whether a node can go here: air, or a dry plant such as grass or a flower. */
    private static boolean canReplace(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || (state.is(CustomTags.NODE_REPLACEABLE) && state.getFluidState().isEmpty());
    }

    /** Removes the plant at the position, both halves if it is a tall one, so no half is left floating. */
    private static void clearPlant(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(DoublePlantBlock.HALF)) {
            BlockPos other = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() :
                    pos.below();
            if (level.getBlockState(other).is(state.getBlock())) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Rolls a node's type: special or not, then a type from that pool by weight, then the biome overrides,
     * unless the rolled type is protected from them.
     * Returns null if no registered type can generate.
     */
    public static @Nullable NodeType pickType(AuraNodeConfiguration config, Holder<Biome> biome, RandomSource random) {
        boolean special = random.nextInt(config.specialRarity()) == 0;
        NodeType type = pickFromPool(special, random);
        if (type == null && special) {
            type = pickFromPool(false, random);
        }
        if (type != null && type.generation().protectedFromOverrides()) {
            return type;
        }
        for (AuraNodeConfiguration.BiomeOverride override : config.biomeOverrides()) {
            if (override.biomes().contains(biome) && random.nextFloat() < override.chance()) {
                NodeType overridden = ArcanaNodeTypes.get(override.type());
                if (overridden != null) {
                    return overridden;
                }
            }
        }
        return type;
    }

    private static @Nullable NodeType pickFromPool(boolean special, RandomSource random) {
        Map<NodeType, Integer> types = new LinkedHashMap<>();
        for (NodeType type : ArcanaNodeTypes.all()) {
            NodeType.Generation generation = type.generation();
            if (generation.special() == special && generation.weight() > 0) {
                types.put(type, generation.weight());
            }
        }
        return types.isEmpty() ? null : NodeApiImpl.pick(types, random);
    }
}
