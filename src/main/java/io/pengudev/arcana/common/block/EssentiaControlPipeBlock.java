package io.pengudev.arcana.common.block;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.FilteredPipeBlockEntity;
import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
        registerDefaultState(defaultBlockState().setValue(POWERED, false).setValue(PipeTier.PROPERTY, PipeTier.NONE));
    }

    /** Shared between tiers: the tier of the first pipe it joined, kept while it still joins a pipe of it. */
    @Override
    public PipeTier tier(BlockState state) {
        return state.getValue(PipeTier.PROPERTY);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED, PipeTier.PROPERTY);
    }

    @Override
    protected @Nullable Block wandConversion() {
        return null;
    }

    @Override
    protected BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        PipeTier tier = tier(state);
        if (tier == PipeTier.NONE || !joinsPipeOf(state, level, pos, tier)) {
            tier = firstJoinableTier(state, level, pos);
        }
        BlockState connected = super.withConnections(state.setValue(PipeTier.PROPERTY, tier), level, pos);
        return level instanceof Level world ? connected.setValue(POWERED, world.hasNeighborSignal(pos)) : connected;
    }

    private boolean joinsPipeOf(BlockState state, BlockGetter level, BlockPos pos, PipeTier tier) {
        for (Direction side : Direction.values()) {
            BlockState neighbour = level.getBlockState(pos.relative(side));
            if (opensTo(state, side) && neighbour.getBlock() instanceof BaseEssentiaPipeBlock pipe &&
                    pipe.tier(neighbour) == tier && pipe.opensTo(neighbour, side.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    private PipeTier firstJoinableTier(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState neighbour = level.getBlockState(pos.relative(side));
            if (opensTo(state, side) && neighbour.getBlock() instanceof BaseEssentiaPipeBlock pipe &&
                    pipe.tier(neighbour) != PipeTier.NONE && pipe.opensTo(neighbour, side.getOpposite())) {
                return pipe.tier(neighbour);
            }
        }
        return PipeTier.NONE;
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

    protected static boolean filterPasses(BlockGetter level, BlockPos pos, @Nullable Aspect aspect) {
        return aspect == null || !(level.getBlockEntity(pos) instanceof FilteredPipeBlockEntity pipe) ||
                pipe.matchesFilter(aspect);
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
