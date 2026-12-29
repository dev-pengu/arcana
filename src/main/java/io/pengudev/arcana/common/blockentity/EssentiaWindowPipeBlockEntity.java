package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaWindowPipeBlockEntity extends EssentiaPipeBlockEntity {

    private float fillBefore;
    private long changedAt = Long.MIN_VALUE;

    public EssentiaWindowPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaWindowPipeBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_WINDOW_PIPE.get(), pos, state);
    }

    @Override
    protected boolean syncsContents() {
        return true;
    }

    @Override
    protected void loadContents(CompoundTag tag) {
        boolean animate = level != null && level.isClientSide;
        float before = animate ? shownFill(0) : 0;
        super.loadContents(tag);
        if (animate) {
            fillBefore = before;
            changedAt = level.getGameTime();
        }
    }

    public float shownFill(float partialTick) {
        float target = (float) getAmount() / CAPACITY;
        if (level == null || changedAt == Long.MIN_VALUE) {
            return target;
        }
        float progress = Mth.clamp((level.getGameTime() - changedAt + partialTick) / STEP_TICKS, 0, 1);
        return Mth.lerp(progress, fillBefore, target);
    }
}
