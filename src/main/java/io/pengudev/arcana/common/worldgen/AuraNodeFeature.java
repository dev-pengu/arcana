package io.pengudev.arcana.common.worldgen;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeApiImpl;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Places one aura node, floating {@linkplain AuraNodeConfiguration#height() some way} above the position the
 * placed feature chose, with a random type, modifier and aspects. The aspects come from the
 * {@code arcana/node_aspects} weights for the biome there and the type. Places nothing if the spot isn't air.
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
        if (!level.isEmptyBlock(pos) || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        NodeType type = pickType(config, random);
        if (type == null || config.modifiers().isEmpty()) {
            return false;
        }
        NodeModifier modifier = NodeApiImpl.pick(config.modifiers(), random);
        AspectList aspects = NodeApiImpl.INSTANCE.rollAspects(level.getBiome(pos), type, modifier,
                config.aspectCount().sample(random), config.maxVis().getMinValue(), config.maxVis().getMaxValue(),
                random);
        if (aspects.isEmpty()) {
            return false;
        }
        return NodeApiImpl.INSTANCE.placeNode(level, pos, type, modifier, aspects) != null;
    }

    private static NodeType pickType(AuraNodeConfiguration config, RandomSource random) {
        Map<NodeType, Integer> types = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, Integer> entry : config.types().entrySet()) {
            NodeType type = ArcanaNodeTypes.get(entry.getKey());
            if (type != null) {
                types.put(type, entry.getValue());
            }
        }
        return types.isEmpty() ? null : NodeApiImpl.pick(types, random);
    }
}
