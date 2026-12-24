package io.pengudev.arcana.common.node;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.module.NodeAPI;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Implementation of the node API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeApiImpl implements NodeAPI {

    public static final NodeApiImpl INSTANCE = new NodeApiImpl();

    @Override
    public @Nullable NodeType getNodeType(ResourceLocation id) {
        return ArcanaNodeTypes.get(id);
    }

    @Override
    public Collection<NodeType> nodeTypes() {
        return ArcanaNodeTypes.all();
    }

    @Override
    public @Nullable AuraNode getNode(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AuraNodeBlockEntity node ? node : null;
    }

    @Override
    public Map<Aspect, Integer> aspectWeights(Holder<Biome> biome, NodeType type) {
        return NodeAspectWeights.weights(biome, type);
    }

    @Override
    public AspectList rollAspects(Holder<Biome> biome, NodeType type, NodeModifier modifier, int count, int minVis,
                                  int maxVis, RandomSource random) {
        Map<Aspect, Integer> weights = new LinkedHashMap<>(aspectWeights(biome, type));
        List<AspectStack> rolled = new ArrayList<>();
        for (int i = 0; i < Math.max(1, count) && !weights.isEmpty(); i++) {
            Aspect aspect = pick(weights, random);
            weights.remove(aspect);
            int amount = Mth.randomBetweenInclusive(random, Math.min(minVis, maxVis), Math.max(minVis, maxVis));
            rolled.add(new AspectStack(aspect, Math.max(1, Math.round(amount * modifier.capacityMultiplier()))));
        }
        return AspectList.of(rolled);
    }

    @Override
    public @Nullable AuraNode placeNode(LevelAccessor level, BlockPos pos, NodeType type, NodeModifier modifier,
                                        AspectList maxVis) {
        if (!level.setBlock(pos, ArcanaBlocks.AURA_NODE.getDefaultState(), Block.UPDATE_ALL) ||
                !(level.getBlockEntity(pos) instanceof AuraNodeBlockEntity node)) {
            return null;
        }
        node.initialize(type, modifier, maxVis);
        return node;
    }

    public static <T> T pick(Map<T, Integer> weights, RandomSource random) {
        int total = 0;
        for (int weight : weights.values()) {
            total += weight;
        }
        int roll = random.nextInt(total);
        for (Map.Entry<T, Integer> entry : weights.entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("Weighted pick fell off the end");
    }
}
