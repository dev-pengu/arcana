package io.pengudev.arcana.common.block;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.alchemy.PipeNetworks;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPipeBlock extends BaseEntityBlock implements WandUsable {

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

    public EssentiaPipeBlock(Properties properties) {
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

    protected boolean opensTo(BlockState state, Direction side) {
        return true;
    }

    public boolean connectsTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (!opensTo(state, side)) {
            return false;
        }
        BlockPos next = pos.relative(side);
        BlockState neighbour = level.getBlockState(next);
        if (neighbour.getBlock() instanceof EssentiaPipeBlock pipe) {
            return pipe.opensTo(neighbour, side.getOpposite());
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
            level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        return state.setValue(CONNECTIONS.get(side), connectsTo(state, level, pos, side));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos from,
                                boolean moving) {
        super.neighborChanged(state, level, pos, neighbour, from, moving);
        Direction side = Direction.fromDelta(from.getX() - pos.getX(), from.getY() - pos.getY(),
                from.getZ() - pos.getZ());
        if (side == null) {
            return;
        }
        BlockState updated = state.setValue(CONNECTIONS.get(side), connectsTo(state, level, pos, side));
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        }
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
        Block converted = wandConversion();
        if (converted == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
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
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        PipeNetworks.changed(level);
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
