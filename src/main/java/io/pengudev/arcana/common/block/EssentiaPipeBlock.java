package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.wand.WandUsable;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPipeBlock extends BaseEssentiaPipeBlock implements WandUsable {

    public EssentiaPipeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public PipeTier tier(BlockState state) {
        return PipeTier.BASIC;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty() ||
                !(level.getBlockEntity(pos) instanceof EssentiaPipeBlockEntity pipe) || pipe.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            pipe.release(pos.above());
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.2F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6,
                        0.15, 0.15, 0.15, 0.02);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected @Nullable Block wandConversion() {
        return this == ArcanaBlocks.ESSENTIA_PIPE.get() ? ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get() : null;
    }

    @Override
    public InteractionResult useWand(BlockState state, Level level, BlockPos pos, Player player, ItemStack device,
                                     BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        InteractionResult cut = cutWithWand(state, level, pos, hit);
        Block converted = wandConversion();
        if (cut != InteractionResult.PASS || converted == null) {
            return cut;
        }
        if (!level.isClientSide) {
            replaceKeepingContents(level, pos, state, converted.defaultBlockState());
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void replaceKeepingContents(Level level, BlockPos pos, BlockState from, BlockState to) {
        for (BooleanProperty connection : CONNECTIONS.values()) {
            if (from.hasProperty(connection) && to.hasProperty(connection)) {
                to = to.setValue(connection, from.getValue(connection));
            }
        }
        CompoundTag contents = level.getBlockEntity(pos) instanceof EssentiaPipeBlockEntity old ?
                old.takeContents() : null;
        level.setBlock(pos, to, Block.UPDATE_ALL);
        if (contents != null && level.getBlockEntity(pos) instanceof EssentiaPipeBlockEntity replaced) {
            replaced.adoptContents(contents);
            refreshConnections(level, pos);
            for (Direction side : Direction.values()) {
                refreshConnections(level, pos.relative(side));
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        EssentiaPipeBlockEntity pipe = !state.is(newState.getBlock()) &&
                level.getBlockEntity(pos) instanceof EssentiaPipeBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (pipe != null && !level.isClientSide) {
            pipe.release(pos);
        }
    }

    protected BlockEntityType<? extends EssentiaPipeBlockEntity> blockEntityType() {
        return ArcanaBlockEntities.ESSENTIA_PIPE.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        if (level.isClientSide || type != blockEntityType()) {
            return null;
        }
        BlockEntityTicker<EssentiaPipeBlockEntity> ticker = EssentiaPipeBlockEntity::serverTick;
        return (BlockEntityTicker<T>) ticker;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaPipeBlockEntity(pos, state);
    }
}
