package io.pengudev.arcana.common.block;

import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;
import io.pengudev.arcana.multiblock.MultiblockMatch;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrucibleBlock extends BaseEntityBlock {

    public static final VoxelShape INSIDE = box(2, 4, 2, 14, 15, 14);

    private static final VoxelShape SHAPE = Shapes.join(box(0, 0, 0, 16, 15, 16),
            Shapes.or(box(0, 0, 3, 16, 3, 13), box(3, 0, 0, 13, 3, 16), box(2, 0, 2, 14, 2, 14), INSIDE),
            BooleanOp.ONLY_FIRST);

    /** How many heights the water is drawn at, from a {@link #SEGMENT_MB} to full. */
    public static final int SEGMENTS = 4;
    public static final int SEGMENT_MB = Crucible.WATER_CAPACITY / SEGMENTS;

    /**
     * How high the water is drawn, in segments: the block entity's millibuckets of water, rounded up so any water
     * shows. The block entity holds the true amount.
     */
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, SEGMENTS);

    private static final double FLOOR_HEIGHT = 4.0 / 16.0;
    private static final double FULL_HEIGHT = 13.0 / 16.0;

    public CrucibleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, 0));
    }

    public static double waterHeight(int water) {
        return FLOOR_HEIGHT + (FULL_HEIGHT - FLOOR_HEIGHT) * water / SEGMENTS;
    }

    public static double waterHeight(BlockState state) {
        return waterHeight(state.getValue(WATER));
    }

    public static int segments(int millibuckets) {
        return Mth.positiveCeilDiv(Math.max(millibuckets, 0), SEGMENT_MB);
    }

    /** Multiblock Former */
    public static void formCrucibleFromCauldron(Level level, MultiblockMatch match, BlockPos clicked, Player player,
                                                ItemStack device) {
        level.setBlock(clicked, ArcanaBlocks.CRUCIBLE.getDefaultState(), Block.UPDATE_ALL);
        level.playSound(null, clicked, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ENCHANT, clicked.getX() + 0.5, clicked.getY() + 1.0,
                    clicked.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.5);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER);
    }

    public static boolean isHeated(Level level, BlockPos crucible) {
        BlockPos below = crucible.below();
        BlockState state = level.getBlockState(below);
        if (!state.is(CustomTags.CRUCIBLE_HEAT_SOURCES)) {
            return false;
        }
        FluidState fluid = state.getFluidState();
        return fluid.isEmpty() || fluid.isSource();
    }

    @Override
    public void handlePrecipitation(BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation) {
        if (precipitation == Biome.Precipitation.RAIN &&
                level.getRandom().nextDouble() < ConfigModules.get(AlchemyConfig.class).rainFillChance &&
                level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
            crucible.addWater(SEGMENT_MB);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully() && entity instanceof LivingEntity living &&
                !EnchantmentHelper.hasFrostWalker(living) && isHeated(level, pos)) {
            entity.hurt(level.damageSources().hotFloor(), 1.0F);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible)) {
            return InteractionResult.PASS;
        }
        int water = crucible.getWater();
        boolean full = water >= Crucible.WATER_CAPACITY;
        if (player.isShiftKeyDown() && held.isEmpty()) {
            if (water == 0 && crucible.getAspects().isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                crucible.empty();
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.is(Items.WATER_BUCKET) && !full) {
            if (!level.isClientSide && crucible.fill(false)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
                player.awardStat(Stats.FILL_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(held.getItem()));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.is(Items.BUCKET) && full) {
            if (!level.isClientSide) {
                crucible.wasteAll(pos.above());
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player,
                        new ItemStack(Items.WATER_BUCKET)));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(held.getItem()));
                crucible.setWater(0);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        CrucibleBlockEntity crucible = !state.is(newState.getBlock()) &&
                level.getBlockEntity(pos) instanceof CrucibleBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (crucible != null && !level.isClientSide) {
            crucible.wasteAll(pos);
        }
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return createTickerHelper(type, ArcanaBlockEntities.CRUCIBLE.get(),
                level.isClientSide ? CrucibleBlockEntity::clientTick : CrucibleBlockEntity::serverTick);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrucibleBlockEntity(pos, state);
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

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INSIDE;
    }
}
