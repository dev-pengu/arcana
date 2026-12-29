package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.item.HeldEssentia;
import io.pengudev.arcana.common.menu.AlembicMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlembicBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(
            box(1, 1, 1, 15, 15, 15),
            box(0, 2, 0, 16, 4, 16),
            box(0, 12, 0, 16, 14, 16),
            box(4, 0, 4, 12, 2, 12),
            box(4, 14, 4, 12, 16, 12)).optimize();

    public AlembicBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AlembicBlockEntity alembic)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            if (alembic.isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                alembic.release(alembic.aboveStack());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.getItemInHand(hand).getItem() instanceof HeldEssentia.Container) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, alembic, AlembicMenu.opening(alembic));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        AlembicBlockEntity alembic = !state.is(newState.getBlock()) &&
                level.getBlockEntity(pos) instanceof AlembicBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (alembic != null && !level.isClientSide) {
            alembic.release(pos);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlembicBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide ? null :
                createTickerHelper(type, ArcanaBlockEntities.ALEMBIC.get(), AlembicBlockEntity::serverTick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
