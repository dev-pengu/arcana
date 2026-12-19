package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.multiblock.MultiblockMatch;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ResearchTableBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final EnumProperty<TablePart> PART = EnumProperty.create("part", TablePart.class);
    public static final BooleanProperty INK = BooleanProperty.create("ink");
    public static final BooleanProperty PAPER = BooleanProperty.create("paper");

    private static final VoxelShape TOP = Block.box(0, 12, 0, 16, 16, 16);
    private static final VoxelShape[] NORTH_LEGS = { Block.box(1, 0, 1, 4, 12, 4), Block.box(1, 0, 12, 4, 12, 15) };
    private static final Map<Direction, VoxelShape> MAIN_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> SIDE_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            MAIN_SHAPES.put(facing, shape(facing, false));
            SIDE_SHAPES.put(facing, shape(facing, true));
        }
    }

    public ResearchTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, TablePart.MAIN)
                .setValue(INK, false)
                .setValue(PAPER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, INK, PAPER);
    }

    public static BlockPos otherHalf(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(PART).toOther(state.getValue(FACING)));
    }

    public static BlockPos mainHalf(BlockPos pos, BlockState state) {
        return state.getValue(PART) == TablePart.MAIN ? pos : otherHalf(pos, state);
    }

    /**
     * Research Table Multiblock Former
     */
    public static void formFromTables(Level level, MultiblockMatch match, BlockPos clicked, Player player,
                                      ItemStack tools) {
        BlockPos other = match.positions().stream().filter(pos -> !pos.equals(clicked)).findFirst().orElseThrow();
        Direction looking = player.getDirection();
        for (Direction facing : List.of(looking, looking.getClockWise(), looking.getCounterClockWise())) {
            if (clicked.relative(TablePart.MAIN.toOther(facing)).equals(other)) {
                form(level, clicked, other, facing, player, tools);
                return;
            }
            if (clicked.relative(TablePart.SIDE.toOther(facing)).equals(other)) {
                form(level, other, clicked, facing, player, tools);
                return;
            }
        }
    }

    private static void form(Level level, BlockPos main, BlockPos side, Direction facing, Player player,
                             ItemStack tools) {
        BlockState state = ArcanaBlocks.RESEARCH_TABLE.get().defaultBlockState().setValue(FACING, facing);
        level.setBlock(main, state.setValue(PART, TablePart.MAIN), Block.UPDATE_ALL);
        level.setBlock(side, state.setValue(PART, TablePart.SIDE), Block.UPDATE_ALL);
        if (level.getBlockEntity(main) instanceof ResearchTableBlockEntity table) {
            table.getInventory().setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT, tools.copyWithCount(1));
            if (!player.getAbilities().instabuild) {
                tools.shrink(1);
            }
        }
        level.playSound(null, main, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos side = context.getClickedPos().relative(TablePart.MAIN.toOther(facing));
        Level level = context.getLevel();
        if (!level.getBlockState(side).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(side)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(PART, TablePart.MAIN);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            level.setBlock(otherHalf(pos, state), state.setValue(PART, TablePart.SIDE), Block.UPDATE_ALL);
            level.blockUpdated(pos, Blocks.AIR);
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        if (direction == state.getValue(PART).toOther(state.getValue(FACING))) {
            boolean partner = neighbour.is(this) && neighbour.getValue(PART) != state.getValue(PART) &&
                    neighbour.getValue(FACING) == state.getValue(FACING);
            return partner ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == TablePart.SIDE) {
            BlockPos main = otherHalf(pos, state);
            BlockState mainState = level.getBlockState(main);
            if (mainState.is(this) && mainState.getValue(PART) == TablePart.MAIN) {
                if (level.getBlockEntity(main) instanceof ResearchTableBlockEntity table) {
                    table.dropContents();
                }
                level.setBlock(main, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
                level.levelEvent(player, 2001, main, Block.getId(mainState));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ResearchTableBlockEntity table) {
            table.dropContents();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos main = mainHalf(pos, state);
        if (player instanceof ServerPlayer serverPlayer &&
                level.getBlockEntity(main) instanceof ResearchTableBlockEntity table) {
            NetworkHooks.openScreen(serverPlayer, table, main);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == TablePart.MAIN ? new ResearchTableBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == TablePart.MAIN ? MAIN_SHAPES : SIDE_SHAPES).get(state.getValue(FACING));
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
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

    private static VoxelShape shape(Direction facing, boolean side) {
        VoxelShape shape = TOP;
        for (VoxelShape leg : NORTH_LEGS) {
            shape = Shapes.or(shape, rotate(side ? mirrorX(leg) : leg, facing));
        }
        return shape.optimize();
    }

    private static VoxelShape mirrorX(VoxelShape shape) {
        return Shapes.box(1 - shape.max(Direction.Axis.X), shape.min(Direction.Axis.Y), shape.min(Direction.Axis.Z),
                1 - shape.min(Direction.Axis.X), shape.max(Direction.Axis.Y), shape.max(Direction.Axis.Z));
    }

    private static VoxelShape rotate(VoxelShape shape, Direction facing) {
        double x0 = shape.min(Direction.Axis.X), x1 = shape.max(Direction.Axis.X);
        double z0 = shape.min(Direction.Axis.Z), z1 = shape.max(Direction.Axis.Z);
        double y0 = shape.min(Direction.Axis.Y), y1 = shape.max(Direction.Axis.Y);
        return switch (facing) {
            case EAST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
            case SOUTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
            case WEST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
            default -> shape;
        };
    }
}
