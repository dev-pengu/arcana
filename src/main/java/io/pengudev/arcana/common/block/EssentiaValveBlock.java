package io.pengudev.arcana.common.block;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaValveBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

// TODO: an open valve texture, so open and shut valves look different (OPEN and POWERED are in the state)
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaValveBlock extends EssentiaControlPipeBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public EssentiaValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, true));
    }

    public static boolean isOpen(BlockState state) {
        return state.hasProperty(OPEN) && state.getValue(OPEN) && !state.getValue(POWERED);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    public boolean canLeave(BlockState state, BlockGetter level, BlockPos pos, Direction side,
                            @Nullable Aspect aspect) {
        return super.canLeave(state, level, pos, side, aspect) && isOpen(state) && filterPasses(level, pos, aspect);
    }

    @Override
    public boolean canEnter(BlockState state, BlockGetter level, BlockPos pos, Direction travel,
                            @Nullable Aspect aspect) {
        return isOpen(state) && filterPasses(level, pos, aspect);
    }

    @Override
    public InteractionResult useWand(BlockState state, Level level, BlockPos pos, Player player, ItemStack device,
                                     BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        InteractionResult cut = cutWithWand(state, level, pos, hit);
        if (cut != InteractionResult.PASS) {
            return cut;
        }
        if (!level.isClientSide) {
            toggle(state, level, pos, OPEN);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected BlockEntityType<? extends EssentiaPipeBlockEntity> blockEntityType() {
        return ArcanaBlockEntities.ESSENTIA_VALVE.get();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaValveBlockEntity(pos, state);
    }
}
