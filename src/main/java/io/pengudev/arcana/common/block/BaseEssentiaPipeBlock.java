package io.pengudev.arcana.common.block;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.alchemy.PipeNetworks;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Any essentia pipe, of either tier: joining its neighbours, its shape, and the rules for which way essentia may go
 * through it, which both tiers' movement and every network search share.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class BaseEssentiaPipeBlock extends BaseEntityBlock {

    public static final Map<Direction, BooleanProperty> CONNECTIONS = PipeBlock.PROPERTY_BY_DIRECTION;

    private static final VoxelShape CENTRE = box(5, 5, 5, 11, 11, 11);
    private static final VoxelShape[] ARMS = {
            box(6, 0, 6, 10, 6, 10), // down
            box(6, 10, 6, 10, 16, 10), // up
            box(6, 6, 0, 10, 10, 6), // north
            box(6, 6, 10, 10, 10, 16), // south
            box(0, 6, 6, 6, 10, 10), // west
            box(10, 6, 6, 16, 10, 10) // east
    };
    /** Shapes by connections, indexed by a bit per side in 3D data order. */
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int mask = 0; mask < SHAPES.length; mask++) {
            VoxelShape shape = CENTRE;
            for (Direction side : Direction.values()) {
                if ((mask & 1 << side.get3DDataValue()) != 0) {
                    shape = Shapes.or(shape, ARMS[side.get3DDataValue()]);
                }
            }
            SHAPES[mask] = shape.optimize();
        }
    }

    protected BaseEssentiaPipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty connection : CONNECTIONS.values()) {
            state = state.setValue(connection, false);
        }
        registerDefaultState(state);
    }

    public static boolean isConnected(BlockState state, Direction side) {
        BooleanProperty connection = CONNECTIONS.get(side);
        return state.hasProperty(connection) && state.getValue(connection);
    }

    /** Which pipe system this pipe belongs to; {@link PipeTier#NONE} for a valve or conduit not yet joined. */
    public abstract PipeTier tier(BlockState state);

    protected boolean opensTo(BlockState state, Direction side) {
        return true;
    }

    public boolean connectsTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (!opensTo(state, side)) {
            return false;
        }
        BlockPos next = pos.relative(side);
        BlockState neighbour = level.getBlockState(next);
        if (neighbour.getBlock() instanceof BaseEssentiaPipeBlock pipe) {
            return tier(state).joins(pipe.tier(neighbour)) && pipe.opensTo(neighbour, side.getOpposite());
        }
        BlockEntity blockEntity = level.getBlockEntity(next);
        return blockEntity != null &&
                blockEntity.getCapability(EssentiaHandler.CAPABILITY, side.getOpposite()).isPresent();
    }

    protected BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            state = state.setValue(CONNECTIONS.get(side), connectsTo(state, level, pos, side));
        }
        return state;
    }

    public boolean canLeave(BlockState state, BlockGetter level, BlockPos pos, Direction side,
                            @Nullable Aspect aspect) {
        return isConnected(state, side);
    }

    public boolean canEnter(BlockState state, BlockGetter level, BlockPos pos, Direction travel,
                            @Nullable Aspect aspect) {
        return true;
    }

    public @Nullable Direction preferredSide(BlockState state, BlockGetter level, BlockPos pos, Aspect aspect) {
        return null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        CONNECTIONS.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        PipeNetworks.changed(level);
        BlockState connected = withConnections(state, level, pos);
        if (connected != state) {
            level.setBlock(pos, connected, Block.UPDATE_ALL);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        return withConnections(state, level, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos from,
                                boolean moving) {
        super.neighborChanged(state, level, pos, neighbour, from, moving);
        BlockState updated = withConnections(state, level, pos);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        PipeNetworks.changed(level);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (Direction side : Direction.values()) {
            if (isConnected(state, side)) {
                mask |= 1 << side.get3DDataValue();
            }
        }
        return SHAPES[mask];
    }
}
