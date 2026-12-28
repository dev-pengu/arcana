package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.research.KnowledgeLocked;
import io.pengudev.arcana.datagen.research.ResearchIds;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AspectCrystallizerBlock extends BaseEntityBlock implements KnowledgeLocked {

    @Override
    public List<ResourceLocation> requiredKnowledge() {
        return List.of(ResearchIds.Knowledge.ASPECT_CRYSTALLIZATION);
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final AABB TOWER_INSIDE = new AABB(9.02 / 16, 8 / 16.0, 9.02 / 16, 11.98 / 16, 15 / 16.0,
            11.98 / 16);

    public static final AABB ITEM_SPOT = new AABB(8 / 16.0, 14.5 / 16, 6 / 16.0, 8 / 16.0, 14.5 / 16, 6 / 16.0);

    // The model's parts, facing north
    private static final List<AABB> PARTS = List.of(
            part(0, 0, 0, 16, 7, 16), // base
            part(1, 7, 1, 3, 8, 3), part(1, 7, 13, 3, 8, 15), part(13, 7, 13, 15, 8, 15), part(13, 7, 1, 15, 8, 3),
            part(6, 7, 4, 10, 11, 8), part(7, 11, 5, 9, 12, 7), // the crystal's seat
            part(4, 7, 5.5, 6, 15, 6.5), part(10, 7, 5.5, 12, 15, 6.5), // its posts
            part(8, 7, 8, 13, 8, 13), part(9, 8, 9, 12, 16, 12)); // the tower and its plate

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (AABB part : PARTS) {
                shape = Shapes.or(shape, Shapes.create(turned(part, facing)));
            }
            SHAPES.put(facing, shape.optimize());
        }
    }

    public AspectCrystallizerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    private static AABB part(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AABB(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }

    public static AABB turned(AABB box, Direction facing) {
        int turns = Math.floorMod(facing.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4);
        double x0 = box.minX, z0 = box.minZ, x1 = box.maxX, z1 = box.maxZ;
        for (int i = 0; i < turns; i++) {
            double nx0 = 1 - z1, nz0 = x0, nx1 = 1 - z0, nz1 = x1;
            x0 = nx0;
            z0 = nz0;
            x1 = nx1;
            z1 = nz1;
        }
        return new AABB(x0, box.minY, z0, x1, box.maxY, z1);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AspectCrystallizerBlockEntity crystallizer)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean placing = crystallizer.getItem().isEmpty() && AspectCrystallizerBlockEntity.isCatalyst(held);
        boolean taking = held.isEmpty() && !crystallizer.getItem().isEmpty();
        if (!placing && !taking) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (placing) {
                crystallizer.placeCatalyst(held, player.getAbilities().instabuild);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                player.getInventory().placeItemBackInInventory(crystallizer.takeItem());
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        AspectCrystallizerBlockEntity crystallizer = !state.is(newState.getBlock()) &&
                level.getBlockEntity(pos) instanceof AspectCrystallizerBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (crystallizer != null && !level.isClientSide) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), crystallizer.getItem().copy());
            crystallizer.release(pos);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AspectCrystallizerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return createTickerHelper(type, ArcanaBlockEntities.ASPECT_CRYSTALLIZER.get(), level.isClientSide ?
                AspectCrystallizerBlockEntity::clientTick : AspectCrystallizerBlockEntity::serverTick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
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
