package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ArcanaSignBlockEntity extends SignBlockEntity {

    public ArcanaSignBlockEntity(BlockPos pos, BlockState state) {
        super(ArcanaBlockEntities.SIGN.get(), pos, state);
    }
}
