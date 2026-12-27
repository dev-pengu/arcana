package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * How a vacuum jar requests essentia: it marks each pipe that can reach its top, out to a range, with the way
 * toward it and how far. A pipe holding essentia the jar can take then tries that way first (see
 * {@link EssentiaPipeBlockEntity#route}). Where several vacuum jars reach a pipe, the nearest wins.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VacuumRequests {

    /**
     * Marks the pipes leading to the top of a vacuum jar.
     *
     * @param jar     the jar's position
     * @param range   how many pipes out to reach
     * @param version the pipe layout version the marks are good for
     */
    public static void mark(Level level, BlockPos jar, int range, long version) {
        BlockPos top = jar.above();
        BlockState topState = level.getBlockState(top);
        if (!(level.getBlockEntity(top) instanceof EssentiaPipeBlockEntity first) ||
                !EssentiaPipeBlock.isConnected(topState, Direction.DOWN) || !canSend(topState, Direction.DOWN) ||
                !first.offerRequest(jar, Direction.DOWN, 1, version)) {
            return;
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(top);
        seen.add(top);
        while (!queue.isEmpty()) {
            BlockPos nearer = queue.poll();
            BlockState nearerState = level.getBlockState(nearer);
            int distance = level.getBlockEntity(nearer) instanceof EssentiaPipeBlockEntity pipe ?
                    pipe.requestDistance() : range;
            if (distance >= range) {
                continue;
            }
            for (Direction side : Direction.values()) {
                if (!EssentiaPipeBlock.isConnected(nearerState, side)) {
                    continue;
                }
                BlockPos farther = nearer.relative(side);
                Direction toward = side.getOpposite();
                BlockState fartherState = level.getBlockState(farther);
                if (!seen.add(farther) || !EssentiaPipeBlock.isConnected(fartherState, toward) ||
                        !canSend(fartherState, toward) || !canTake(nearerState, toward) ||
                        !(level.getBlockEntity(farther) instanceof EssentiaPipeBlockEntity next)) {
                    continue;
                }
                if (next.offerRequest(jar, toward, distance + 1, version)) {
                    queue.add(farther);
                }
            }
        }
    }

    /** Whether a pipe can send essentia out of a side: a pump only out of its front, a shut valve not at all. */
    private static boolean canSend(BlockState state, Direction side) {
        if (state.getBlock() instanceof EssentiaPumpBlock) {
            return state.getValue(EssentiaPumpBlock.FACING) == side;
        }
        return !(state.getBlock() instanceof EssentiaValveBlock) || EssentiaValveBlock.isOpen(state);
    }

    /** Whether a pipe can take essentia travelling one way: a pump only from behind, a shut valve not at all. */
    private static boolean canTake(BlockState state, Direction travel) {
        if (state.getBlock() instanceof EssentiaPumpBlock) {
            return state.getValue(EssentiaPumpBlock.FACING) == travel;
        }
        return !(state.getBlock() instanceof EssentiaValveBlock) || EssentiaValveBlock.isOpen(state);
    }
}
