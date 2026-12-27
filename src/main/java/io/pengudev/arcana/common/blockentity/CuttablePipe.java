package io.pengudev.arcana.common.blockentity;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A pipe whose sides can be cut with a casting device: a cut side doesn't join the pipe or machine beside it, and
 * takes no essentia from it. Cutting one pipe's side is enough to part two pipes; either one rejoins them.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public interface CuttablePipe {

    /** The tag a pipe saves its cut sides in, a bit per side in 3D data order. */
    String TAG = "Cut";

    boolean isCut(Direction side);

    /** Cuts or rejoins a side; the pipe's connections are left for its block to update. */
    void setCut(Direction side, boolean cut);

    /** Whether the pipe at a position has its side cut; false for anything that isn't a cuttable pipe. */
    static boolean isCut(BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof CuttablePipe pipe && pipe.isCut(side);
    }

    static int with(int mask, Direction side, boolean cut) {
        int bit = 1 << side.get3DDataValue();
        return cut ? mask | bit : mask & ~bit;
    }

    static boolean has(int mask, Direction side) {
        return (mask & 1 << side.get3DDataValue()) != 0;
    }
}
