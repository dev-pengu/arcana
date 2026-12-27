package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.block.JarType;
import io.pengudev.arcana.common.block.PipeTier;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Where an advanced pipe network sends essentia of an aspect from one pipe: every storage the network joins that
 * essentia could reach, best first. Vacuum jars come first, then the rest, each nearest first.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdvancedRoutes {

    static final int DETOUR = 1 << 16;

    public record Target(BlockPos pos, Direction face, boolean vacuum, int cost) {}

    private record Visit(BlockPos pos, int cost, int pipes) {}

    public static List<Target> find(Level level, BlockPos start, Aspect aspect, int range) {
        Map<BlockPos, Integer> best = new HashMap<>();
        Map<BlockPos, Target> targets = new HashMap<>();
        Set<BlockPos> sources = new HashSet<>();
        PriorityQueue<Visit> queue = new PriorityQueue<>(Comparator.comparingInt(Visit::cost));
        queue.add(new Visit(start, 0, 0));
        best.put(start, 0);
        while (!queue.isEmpty()) {
            Visit visit = queue.poll();
            if (visit.cost() > best.getOrDefault(visit.pos(), Integer.MAX_VALUE)) {
                continue;
            }
            BlockPos pos = visit.pos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof BaseEssentiaPipeBlock pipe)) {
                continue;
            }
            Direction preferred = pipe.preferredSide(state, level, pos, aspect);
            for (Direction side : Direction.values()) {
                if (!BaseEssentiaPipeBlock.isConnected(state, side)) {
                    continue;
                }
                BlockPos next = pos.relative(side);
                BlockState nextState = level.getBlockState(next);
                boolean intoPipe = nextState.getBlock() instanceof BaseEssentiaPipeBlock;
                if (!intoPipe && AdvancedEssentiaPipeBlock.isExtracting(state, side)) {
                    sources.add(next);
                    continue;
                }
                if (!pipe.canLeave(state, level, pos, side, aspect)) {
                    continue;
                }
                int cost = visit.cost() + 1 + (preferred != null && preferred != side ? DETOUR : 0);
                if (intoPipe) {
                    BaseEssentiaPipeBlock nextPipe = (BaseEssentiaPipeBlock) nextState.getBlock();
                    if (visit.pipes() < range && nextPipe.tier(nextState) != PipeTier.BASIC &&
                            nextPipe.canEnter(nextState, level, next, side, aspect) &&
                            cost < best.getOrDefault(next, Integer.MAX_VALUE)) {
                        best.put(next, cost);
                        queue.add(new Visit(next, cost, visit.pipes() + 1));
                    }
                    continue;
                }
                Target known = targets.get(next);
                if (known == null || cost < known.cost()) {
                    targets.put(next, new Target(next, side.getOpposite(), isVacuum(level, next), cost));
                }
            }
        }
        List<Target> found = new ArrayList<>();
        for (Target target : targets.values()) {
            if (!sources.contains(target.pos()) && handler(level, target) != null) {
                found.add(target);
            }
        }
        found.sort(Comparator.comparing((Target target) -> !target.vacuum()).thenComparingInt(Target::cost));
        return found;
    }

    private static boolean isVacuum(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof JarBlockEntity jar &&
                jar.getJarType().getTransfer() == JarType.Transfer.PULL;
    }

    public static @Nullable EssentiaHandler handler(Level level, Target target) {
        BlockEntity blockEntity = level.getBlockEntity(target.pos());
        return blockEntity == null ? null :
                blockEntity.getCapability(EssentiaHandler.CAPABILITY, target.face()).resolve().orElse(null);
    }
}
