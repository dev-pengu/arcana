package io.pengudev.arcana.common.block;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.EssentiaConduitBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

// TODO: a directional conduit texture, showing which way it faces (FACING is in the state)
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaConduitBlock extends EssentiaControlPipeBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    public EssentiaConduitBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ENABLED, false));
    }

    public static boolean isActive(BlockState state) {
        return state.hasProperty(ENABLED) && (state.getValue(ENABLED) || state.getValue(POWERED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, ENABLED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    public @Nullable Direction preferredSide(BlockState state, BlockGetter level, BlockPos pos, Aspect aspect) {
        return isActive(state) && filterPasses(level, pos, aspect) ? state.getValue(FACING) : null;
    }

    @Override
    public InteractionResult useWand(BlockState state, Level level, BlockPos pos, Player player, ItemStack device,
                                     BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            InteractionResult cut = cutWithWand(state, level, pos, hit);
            if (cut != InteractionResult.PASS) {
                return cut;
            }
        }
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                Direction next = Direction.from3DDataValue(state.getValue(FACING).get3DDataValue() + 1);
                level.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                toggle(state, level, pos, ENABLED);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected BlockEntityType<? extends EssentiaPipeBlockEntity> blockEntityType() {
        return ArcanaBlockEntities.ESSENTIA_CONDUIT.get();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaConduitBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
