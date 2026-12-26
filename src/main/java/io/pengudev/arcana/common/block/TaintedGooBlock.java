package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.registry.ArcanaMobEffects;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.TaintConfig;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import lombok.Getter;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Tainted goo, in one of two {@link GooForm forms}: gas, which rises, and liquid, which sinks. The two behave alike,
 * mirrored: what's said here of gas holds for liquid upside down.
 *
 * <p>
 * Each block holds 1 to {@link #MAX_UNITS} {@link #UNITS}, a pixel deep each, gas hanging down from the top of the
 * block. Goo rises a whole block at a time, bubbling quickly up through water, lava and goo of the other form, and
 * breaks on its way anything flowing water would break, dropping its items. Goo rising into goo fills it up. Goo
 * that can't rise any higher spreads one unit at a time to its sides, up to {@link #MAX_SPREAD} blocks from where it
 * came to rest, so a thin sheet gathers under the ceiling and thickens until it's whole blocks; those are then a
 * ceiling for the goo below. Goo that reaches the top of the world, or liquid goo the bottom, is gone.
 *
 * <p>
 * Left alone, goo slowly wears away on random ticks: gas loses a unit now and then, liquid a little more often, and
 * liquid with open air above it gives off gas, a unit of liquid becoming a unit of gas.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class TaintedGooBlock extends Block implements LiquidBlockContainer {

    public static final int MAX_UNITS = 16;
    public static final int MAX_SPREAD = 2;

    public static final IntegerProperty UNITS = IntegerProperty.create("units", 1, MAX_UNITS);
    public static final IntegerProperty SPREAD = IntegerProperty.create("spread", 0, MAX_SPREAD);

    @Getter
    private final GooForm form;
    private final Direction flow;

    public TaintedGooBlock(Properties properties, GooForm form) {
        super(properties);
        this.form = form;
        this.flow = form == GooForm.GAS ? Direction.UP : Direction.DOWN;
        registerDefaultState(stateDefinition.any().setValue(UNITS, MAX_UNITS).setValue(SPREAD, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UNITS, SPREAD);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        if (!adjacent.is(this)) {
            return false;
        }
        if (direction.getAxis().isHorizontal()) {
            return adjacent.getValue(UNITS) >= state.getValue(UNITS);
        }
        return direction == flow ? adjacent.getValue(UNITS) == MAX_UNITS : state.getValue(UNITS) == MAX_UNITS;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return type != PathComputationType.WATER;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || living.isSpectator() ||
                !living.getBoundingBox().intersects(gooBox(state).move(pos))) {
            return;
        }
        TaintConfig config = ConfigModules.get(TaintConfig.class);
        int units = state.getValue(UNITS);
        int amplifier = Mth.clamp(units / 3, 1, 3) - 1;
        MobEffect fluxFlu = ArcanaMobEffects.FLUX_FLU.get();
        if (form == GooForm.LIQUID) {
            int duration = config.liquidFluxFluSeconds * 20;
            MobEffectInstance current = living.getEffect(fluxFlu);
            if (current == null || current.getAmplifier() < amplifier ||
                    current.getAmplifier() == amplifier && current.getDuration() < duration - 20) {
                living.addEffect(new MobEffectInstance(fluxFlu, duration, amplifier));
            }
            return;
        }
        if (living.hasEffect(fluxFlu) || living.hasEffect(MobEffects.CONFUSION)) {
            return;
        }
        MobEffectInstance effect = level.random.nextBoolean() ?
                new MobEffectInstance(fluxFlu, config.gasFluxFluSeconds * 20, amplifier) :
                new MobEffectInstance(MobEffects.CONFUSION, (config.baseGasNauseaSeconds + units) * 20);
        if (living.addEffect(effect)) {
            setUnits(level, pos, state, units - 1);
        }
    }

    /** The space the goo fills within its block, a pixel deep for each unit. */
    public AABB gooBox(BlockState state) {
        double depth = (double) state.getValue(UNITS) / MAX_UNITS;
        return form == GooForm.GAS ? new AABB(0, 1 - depth, 0, 1, 1, 1) : new AABB(0, 0, 0, 1, depth, 1);
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        return false;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) {
            scheduleTick(level, pos);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        scheduleTick(level, pos);
        return state;
    }

    private void scheduleTick(LevelAccessor level, BlockPos pos) {
        TaintConfig config = ConfigModules.get(TaintConfig.class);
        BlockState next = level.getBlockState(pos.relative(flow));
        int delay;
        if (canSwapWith(next)) {
            delay = config.gooThroughLiquidTicks;
        } else if (canMoveInto(next)) {
            delay = config.gooMoveTicks;
        } else {
            delay = config.gooSpreadTicks;
        }
        level.scheduleTick(pos, this, delay);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (flow == Direction.UP ? pos.getY() >= level.getMaxBuildHeight() - 1 :
                pos.getY() <= level.getMinBuildHeight()) {
            level.removeBlock(pos, false);
            return;
        }
        if (move(state, level, pos) || spread(state, level, pos, random)) {
            scheduleTick(level, pos);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        decay(state, level, pos, random, ConfigModules.get(TaintConfig.class));
    }

    /**
     * What a random tick does to goo: it may lose a unit and, as liquid of at least two units under open air, may
     * give off a unit of gas above it. The chances come from the given config.
     */
    public void decay(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, TaintConfig config) {
        int units = state.getValue(UNITS);
        double decayChance = form == GooForm.GAS ? config.gasDecayChance : config.liquidDecayChance;
        if (random.nextDouble() < decayChance) {
            units--;
        }
        if (form == GooForm.LIQUID && units >= 2 && random.nextDouble() < config.liquidOffGasChance) {
            BlockPos above = pos.above();
            if (level.getBlockState(above).isAir()) {
                level.setBlock(above, TaintedGoo.block(GooForm.GAS).defaultBlockState().setValue(UNITS, 1),
                        UPDATE_ALL);
                units--;
            }
        }
        if (units != state.getValue(UNITS)) {
            setUnits(level, pos, state, units);
        }
    }

    private boolean move(BlockState state, ServerLevel level, BlockPos pos) {
        BlockPos to = pos.relative(flow);
        BlockState there = level.getBlockState(to);
        int units = state.getValue(UNITS);

        if (there.is(this)) {
            int moved = Math.min(units, MAX_UNITS - there.getValue(UNITS));
            if (moved <= 0) {
                return false;
            }
            level.setBlock(to, there.setValue(UNITS, there.getValue(UNITS) + moved), UPDATE_ALL);
            setUnits(level, pos, state, units - moved);
            return true;
        }

        // Goo moving freely, away from any cloud of its form, starts spreading afresh where it stops.
        BlockState beyond = level.getBlockState(to.relative(flow));
        boolean free = !beyond.is(this) && (canSwapWith(beyond) || canBreak(beyond)) && !nearCloud(level, to);
        BlockState moved = free ? state.setValue(SPREAD, 0) : state;
        if (canSwapWith(there)) {
            // Swap places, so none of the liquid or other goo is lost.
            level.setBlock(to, moved, UPDATE_ALL);
            level.setBlock(pos, there, UPDATE_ALL);
            if (isLiquid(there)) {
                bubble(level, to, there.getFluidState().is(FluidTags.LAVA));
            }
            return true;
        }
        if (!canBreak(there)) {
            return false;
        }
        breakBlock(level, to, there);
        level.setBlock(to, moved, UPDATE_ALL);
        level.removeBlock(pos, false);
        if (isLiquid(level.getBlockState(pos.relative(flow.getOpposite())))) {
            // Just left a liquid behind.
            double y = pos.getY() + (flow == Direction.UP ? 0.1 : 0.9);
            level.sendParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, y, pos.getZ() + 0.5, 6, 0.3, 0.0, 0.3,
                    0.0);
        }
        return true;
    }

    private boolean nearCloud(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = -MAX_SPREAD; dx <= MAX_SPREAD; dx++) {
                int reach = MAX_SPREAD - Math.abs(dx);
                for (int dz = -reach; dz <= reach; dz++) {
                    at.setWithOffset(pos, dx, flow.getStepY() * dy, dz);
                    if (level.isLoaded(at) && level.getBlockState(at).is(this)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean spread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int units = state.getValue(UNITS);
        int spread = state.getValue(SPREAD);
        if (units < 2 || spread >= MAX_SPREAD) {
            return false;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            BlockPos side = pos.relative(direction);
            if (!level.isLoaded(side)) {
                continue;
            }
            BlockState neighbor = level.getBlockState(side);
            if (neighbor.is(this)) {
                if (neighbor.getValue(UNITS) > units - 2) {
                    continue;
                }
                level.setBlock(side, neighbor.setValue(UNITS, neighbor.getValue(UNITS) + 1)
                        .setValue(SPREAD, Math.min(neighbor.getValue(SPREAD), spread + 1)), UPDATE_ALL);
            } else if (canBreak(neighbor)) {
                breakBlock(level, side, neighbor);
                level.setBlock(side, defaultBlockState().setValue(UNITS, 1).setValue(SPREAD, spread + 1),
                        UPDATE_ALL);
            } else {
                continue;
            }
            setUnits(level, pos, state, units - 1);
            return true;
        }
        return false;
    }

    public int add(Level level, BlockPos pos, int units) {
        BlockState there = level.getBlockState(pos);
        if (there.is(this)) {
            int added = Math.min(units, MAX_UNITS - there.getValue(UNITS));
            if (added > 0) {
                level.setBlock(pos, there.setValue(UNITS, there.getValue(UNITS) + added), UPDATE_ALL);
            }
            return added;
        }
        if (!canBreak(there)) {
            return 0;
        }
        int added = Math.min(units, MAX_UNITS);
        breakBlock(level, pos, there);
        level.setBlock(pos, defaultBlockState().setValue(UNITS, added), UPDATE_ALL);
        return added;
    }

    private static void setUnits(Level level, BlockPos pos, BlockState state, int units) {
        if (units <= 0) {
            level.removeBlock(pos, false);
        } else {
            level.setBlock(pos, state.setValue(UNITS, units), UPDATE_ALL);
        }
    }

    private static void bubble(ServerLevel level, BlockPos pos, boolean lava) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        RandomSource random = level.getRandom();
        if (lava) {
            level.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.25, 0.25, 0.25, 0.0);
            if (random.nextInt(4) == 0) {
                level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4F,
                        0.9F + random.nextFloat() * 0.2F);
            }
        } else {
            level.sendParticles(ParticleTypes.BUBBLE, x, y, z, 8, 0.25, 0.25, 0.25, 0.05);
            if (random.nextInt(4) == 0) {
                level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 0.5F,
                        0.9F + random.nextFloat() * 0.2F);
            }
        }
    }

    private boolean canMoveInto(BlockState state) {
        return state.is(this) ? state.getValue(UNITS) < MAX_UNITS : canSwapWith(state) || canBreak(state);
    }

    private boolean canSwapWith(BlockState state) {
        return isLiquid(state) || state.getBlock() instanceof TaintedGooBlock goo && goo.form != form;
    }

    private static boolean isLiquid(BlockState state) {
        return state.getBlock() instanceof LiquidBlock;
    }

    public static boolean canBreak(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        Block block = state.getBlock();
        // The same checks as FlowingFluid#canHoldFluid, except that goo can't sit inside a block as water can.
        if (block instanceof LiquidBlockContainer || block instanceof LiquidBlock || block instanceof DoorBlock ||
                !state.getFluidState().isEmpty() || state.is(BlockTags.SIGNS) || state.is(Blocks.LADDER) ||
                state.is(Blocks.SUGAR_CANE) || state.is(Blocks.BUBBLE_COLUMN) || state.is(Blocks.NETHER_PORTAL) ||
                state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY) || state.is(Blocks.STRUCTURE_VOID) ||
                state.is(Blocks.MOVING_PISTON)) {
            return false;
        }
        return !state.blocksMotion();
    }

    private static void breakBlock(Level level, BlockPos pos, BlockState state) {
        if (!state.isAir()) {
            BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            dropResources(state, level, pos, blockEntity);
        }
    }
}
