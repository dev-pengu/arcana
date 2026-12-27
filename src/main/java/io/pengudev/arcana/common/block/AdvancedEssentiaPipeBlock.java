package io.pengudev.arcana.common.block;

import io.pengudev.arcana.common.blockentity.AdvancedEssentiaPipeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.wand.WandUsable;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An advanced essentia pipe. Advanced pipes hold nothing: every few ticks, each side in extract mode moves as much
 * essentia as it can from the storage there straight to the storage it's bound for (see
 * {@link AdvancedEssentiaPipeBlockEntity}). They join only other advanced pipes, valves and conduits that belong to
 * the advanced network, and anything holding essentia.
 *
 * <p>
 * A casting device used sneaking on the arm facing a storage puts that side in extract mode, shown by a pump over the
 * end, or takes it out again. Used without sneaking, it cuts the arm, as on any pipe.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AdvancedEssentiaPipeBlock extends BaseEssentiaPipeBlock implements WandUsable {

    public static final Map<Direction, BooleanProperty> EXTRACT = Util.make(new EnumMap<>(Direction.class), map -> {
        for (Direction side : Direction.values()) {
            map.put(side, BooleanProperty.create("extract_" + side.getSerializedName()));
        }
    });

    public AdvancedEssentiaPipeBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();
        for (BooleanProperty extract : EXTRACT.values()) {
            state = state.setValue(extract, false);
        }
        registerDefaultState(state);
    }

    public static boolean isExtracting(BlockState state, Direction side) {
        BooleanProperty extract = EXTRACT.get(side);
        return state.hasProperty(extract) && state.getValue(extract);
    }

    public static boolean isExtractingAny(BlockState state) {
        for (Direction side : Direction.values()) {
            if (isExtracting(state, side)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public PipeTier tier(BlockState state) {
        return PipeTier.ADVANCED;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        EXTRACT.values().forEach(builder::add);
    }

    public boolean facesStorage(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return isConnected(state, side) && !(level.getBlockState(pos.relative(side))
                .getBlock() instanceof BaseEssentiaPipeBlock);
    }

    @Override
    protected BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState connected = super.withConnections(state, level, pos);
        for (Direction side : Direction.values()) {
            if (isExtracting(connected, side) && !facesStorage(connected, level, pos, side)) {
                connected = connected.setValue(EXTRACT.get(side), false);
            }
        }
        return connected;
    }

    @Override
    public InteractionResult useWand(BlockState state, Level level, BlockPos pos, Player player, ItemStack device,
                                     BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            return cutWithWand(state, level, pos, hit);
        }
        Direction side = storageArm(state, level, pos, hit);
        if (side == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean extracting = !isExtracting(state, side);
            level.setBlock(pos, state.setValue(EXTRACT.get(side), extracting), Block.UPDATE_ALL);
            level.playSound(null, pos, extracting ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                    SoundSource.BLOCKS, 0.4F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private @Nullable Direction storageArm(BlockState state, BlockGetter level, BlockPos pos, BlockHitResult hit) {
        Vec3 offset = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        Direction along = Direction.getNearest(offset.x, offset.y, offset.z);
        if (facesStorage(state, level, pos, along)) {
            return along;
        }
        return facesStorage(state, level, pos, hit.getDirection()) ? hit.getDirection() : null;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdvancedEssentiaPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        if (level.isClientSide || type != ArcanaBlockEntities.ADVANCED_ESSENTIA_PIPE.get() ||
                !isExtractingAny(state)) {
            return null;
        }
        BlockEntityTicker<AdvancedEssentiaPipeBlockEntity> ticker = AdvancedEssentiaPipeBlockEntity::serverTick;
        return (BlockEntityTicker<T>) ticker;
    }
}
