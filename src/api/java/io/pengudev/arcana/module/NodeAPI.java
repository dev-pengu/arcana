package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;

/**
 * API module for aura nodes. Get it from {@code ArcanaAPI.get().node()}.
 *
 * <p>
 * Which aspects a new node gets comes from the {@code arcana/node_aspects} datapack files. Each gives
 * aspects a weight for every node, for nodes in biomes (by id or {@code #tag}) and for nodes of a type,
 * and an aspect's chance is its total weight from every entry that matches:
 *
 * <pre>{@code
 * {
 *   "base": {"arcana:fire": 10, "arcana:water": 10},
 *   "biomes": {"#forge:is_desert": {"arcana:fire": 30}},
 *   "types": {"arcana:eldritch": {"arcana:chaos": 40}}
 * }
 * }</pre>
 *
 * The same file in several datapacks is merged from the lowest-priority pack up, a higher pack's
 * entries replacing a lower pack's for the same keys, or the whole file if it sets
 * {@code "replace": true}. Different files add together.
 */
public interface NodeAPI {

    /** Returns the type with the id, or {@code null} if none is registered with it. */
    @Nullable
    NodeType getNodeType(ResourceLocation id);

    /** Returns every registered node type, in registration order. */
    Collection<NodeType> nodeTypes();

    /** Returns the node at the position, or {@code null} if there is none. */
    @Nullable
    AuraNode getNode(BlockGetter level, BlockPos pos);

    /**
     * Returns how likely a new node of the type in the biome is to get each aspect, from the
     * {@code arcana/node_aspects} datapack files. Aspects with no weight are left out. Only valid on the
     * server, once datapacks have loaded.
     */
    Map<Aspect, Integer> aspectWeights(Holder<Biome> biome, NodeType type);

    /**
     * Rolls a node's maximum vis of each aspect, the aspects chosen by {@link #aspectWeights}.
     *
     * @param count  how many different aspects, at least 1; fewer if not that many have weight
     * @param minVis the smallest maximum an aspect can get, before the modifier
     * @param maxVis the largest maximum an aspect can get, before the modifier
     */
    AspectList rollAspects(Holder<Biome> biome, NodeType type, NodeModifier modifier, int count, int minVis,
                           int maxVis, RandomSource random);

    /**
     * Places a node, full of vis, replacing whatever was at the position.
     *
     * @param maxVis each aspect the node has and its maximum
     * @return the node, or {@code null} if it couldn't be placed
     */
    @Nullable
    AuraNode placeNode(LevelAccessor level, BlockPos pos, NodeType type, NodeModifier modifier, AspectList maxVis);
}
