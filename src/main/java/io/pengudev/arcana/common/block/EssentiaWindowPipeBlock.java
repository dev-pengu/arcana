package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaWindowPipeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaWindowPipeBlock extends EssentiaPipeBlock {

    public EssentiaWindowPipeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected Block wandConversion() {
        return ArcanaBlocks.ESSENTIA_PIPE.get();
    }

    @Override
    protected BlockEntityType<? extends EssentiaPipeBlockEntity> blockEntityType() {
        return ArcanaBlockEntities.ESSENTIA_WINDOW_PIPE.get();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaWindowPipeBlockEntity(pos, state);
    }
}
