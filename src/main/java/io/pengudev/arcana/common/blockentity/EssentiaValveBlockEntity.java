package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaValveBlockEntity extends FilteredPipeBlockEntity {

    public EssentiaValveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaValveBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_VALVE.get(), pos, state);
    }

    public boolean passes(Aspect aspect) {
        BlockState state = level == null ? getBlockState() : level.getBlockState(worldPosition);
        return EssentiaValveBlock.isOpen(state) && matchesFilter(aspect);
    }

    @Override
    public int receive(Aspect aspect, int amount, Direction travel, boolean simulate) {
        return passes(aspect) ? super.receive(aspect, amount, travel, simulate) : 0;
    }

    @Override
    protected boolean canPass(Direction side, Aspect aspect) {
        return passes(aspect);
    }
}
