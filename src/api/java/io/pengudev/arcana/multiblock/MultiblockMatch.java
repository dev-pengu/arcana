package io.pengudev.arcana.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

/**
 * A complete {@link Multiblock} found in the world.
 *
 * @param multiblock the structure
 * @param origin     where the pattern's bottom north-west corner landed
 * @param rotation   how the pattern is turned
 * @param positions  where each of the pattern's {@linkplain Multiblock#cells() cells} is, in the same order
 */
public record MultiblockMatch(Multiblock multiblock, BlockPos origin, Rotation rotation, List<BlockPos> positions) {

    public MultiblockMatch {
        positions = List.copyOf(positions);
    }
}
