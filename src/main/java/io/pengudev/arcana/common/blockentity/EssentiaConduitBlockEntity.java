package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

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
}
