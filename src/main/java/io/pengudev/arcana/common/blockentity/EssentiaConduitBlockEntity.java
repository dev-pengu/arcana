package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.block.EssentiaConduitBlock;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaConduitBlockEntity extends FilteredPipeBlockEntity {

    public EssentiaConduitBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaConduitBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_CONDUIT.get(), pos, state);
    }

    @Override
    protected List<Direction> route(Direction travel, RandomSource random) {
        List<Direction> usual = super.route(travel, random);
        BlockState state = level == null ? getBlockState() : level.getBlockState(worldPosition);
        if (!EssentiaConduitBlock.isActive(state) || !matchesFilter(getAspect())) {
            return usual;
        }
        Direction facing = state.getValue(EssentiaConduitBlock.FACING);
        List<Direction> redirected = new ArrayList<>(usual.size());
        redirected.add(facing);
        for (Direction side : usual) {
            if (side != facing) {
                redirected.add(side);
            }
        }
        return redirected;
    }
}
