package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.FilteredPipeBlockEntity;
import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class EssentiaControlPipeBlock extends EssentiaPipeBlock {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    protected EssentiaControlPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    @Override
    protected @Nullable Block wandConversion() {
        return null;
    }

    @Override
    protected BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState connected = super.withConnections(state, level, pos);
        return level instanceof Level world ? connected.setValue(POWERED, world.hasNeighborSignal(pos)) : connected;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos from,
                                boolean moving) {
        super.neighborChanged(state, level, pos, neighbour, from, moving);
        BlockState current = level.getBlockState(pos);
        boolean powered = level.hasNeighborSignal(pos);
        if (current.is(this) && current.getValue(POWERED) != powered) {
            level.setBlock(pos, current.setValue(POWERED, powered), Block.UPDATE_ALL);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof FilteredPipeBlockEntity pipe)) {
            return super.use(state, level, pos, player, hand, hit);
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.is(CustomTags.ASPECT_CRYSTALS)) {
            if (!level.isClientSide) {
                ItemStack old = pipe.swapFilter(held);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                if (!old.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(old);
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.isEmpty() && !pipe.getFilterStack().isEmpty()) {
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(pipe.swapFilter(ItemStack.EMPTY));
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    protected void toggle(BlockState state, Level level, BlockPos pos, BooleanProperty property) {
        boolean on = !state.getValue(property);
        level.setBlock(pos, state.setValue(property, on), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, on ? 0.6F : 0.5F);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FilteredPipeBlockEntity pipe) {
            pipe.dropFilter();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
