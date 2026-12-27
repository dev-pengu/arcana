package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.alchemy.AdvancedRoutes;
import io.pengudev.arcana.common.alchemy.AdvancedRoutes.Target;
import io.pengudev.arcana.common.alchemy.PipeNetworks;
import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An advanced pipe. It holds no essentia: every {@link AlchemyConfig#advancedPipeTicks} ticks, each side in extract
 * mode moves as much as the network's storage can take of each aspect in the storage there, straight to it, best
 * target first (see {@link AdvancedRoutes}). Essentia offered to the pipe by anything else (a pressurized jar, a
 * machine) goes on the same way, or isn't taken. Nothing is ever left in the pipes, so they never clog.
 *
 * <p>
 * Where each aspect goes is worked out once and kept until the pipe layout changes ({@link PipeNetworks}).
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AdvancedEssentiaPipeBlockEntity extends BlockEntity implements CuttablePipe {

    private final Map<Aspect, List<Target>> routes = new HashMap<>();
    private long routesVersion = -1;

    @SuppressWarnings("unchecked")
    private final LazyOptional<EssentiaHandler>[] sides = Util.make(new LazyOptional[6], array -> {
        for (Direction side : Direction.values()) {
            array[side.get3DDataValue()] = LazyOptional.of(() -> new Side(side));
        }
    });

    /** Its cut sides, a bit per side, see {@link CuttablePipe}. */
    private int cut;

    public AdvancedEssentiaPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean isCut(Direction side) {
        return CuttablePipe.has(cut, side);
    }

    @Override
    public void setCut(Direction side, boolean cut) {
        this.cut = CuttablePipe.with(this.cut, side, cut);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (cut != 0) {
            tag.putByte(TAG, (byte) cut);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        cut = tag.getByte(TAG);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public AdvancedEssentiaPipeBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ADVANCED_ESSENTIA_PIPE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AdvancedEssentiaPipeBlockEntity pipe) {
        int every = ConfigModules.get(AlchemyConfig.class).advancedPipeTicks;
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), every) == 0) {
            pipe.extract(state);
        }
    }

    void extract(BlockState state) {
        if (level == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (!AdvancedEssentiaPipeBlock.isExtracting(state, side)) {
                continue;
            }
            BlockPos from = worldPosition.relative(side);
            BlockEntity storage = level.getBlockEntity(from);
            EssentiaHandler source = storage == null ? null :
                    storage.getCapability(EssentiaHandler.CAPABILITY, side.getOpposite()).resolve().orElse(null);
            if (source == null) {
                continue;
            }
            for (Aspect aspect : List.copyOf(source.getAspects())) {
                int available = source.extract(aspect, Integer.MAX_VALUE, true);
                if (available > 0) {
                    send(aspect, available, from, source);
                }
            }
        }
    }

    private int send(Aspect aspect, int amount, BlockPos from, @Nullable EssentiaHandler source) {
        if (level == null) {
            return 0;
        }
        int sent = 0;
        for (Target target : routes(aspect)) {
            if (sent >= amount) {
                break;
            }
            if (target.pos().equals(from)) {
                continue;
            }
            EssentiaHandler handler = AdvancedRoutes.handler(level, target);
            int fits = handler == null ? 0 : handler.insert(aspect, amount - sent, true);
            if (fits <= 0) {
                continue;
            }
            int taken = source == null ? fits : source.extract(aspect, fits, false);
            int put = handler.insert(aspect, taken, false);
            if (put < taken && source != null) {
                source.insert(aspect, taken - put, false);
            }
            sent += source == null ? put : taken;
        }
        return sent;
    }

    private int room(Aspect aspect, int amount, BlockPos from) {
        if (level == null) {
            return 0;
        }
        int room = 0;
        for (Target target : routes(aspect)) {
            if (room >= amount) {
                break;
            }
            EssentiaHandler handler = target.pos().equals(from) ? null : AdvancedRoutes.handler(level, target);
            room += handler == null ? 0 : handler.insert(aspect, amount - room, true);
        }
        return Math.min(room, amount);
    }

    public List<Target> routes(Aspect aspect) {
        if (level == null) {
            return List.of();
        }
        long version = PipeNetworks.version(level);
        if (version != routesVersion) {
            routes.clear();
            routesVersion = version;
        }
        return routes.computeIfAbsent(aspect, key -> AdvancedRoutes.find(level, worldPosition, key,
                ConfigModules.get(AlchemyConfig.class).advancedPipeRange));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == EssentiaHandler.CAPABILITY && side != null) {
            return sides[side.get3DDataValue()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<EssentiaHandler> side : sides) {
            side.invalidate();
        }
    }

    private final class Side implements EssentiaHandler {

        private final Direction side;

        Side(Direction side) {
            this.side = side;
        }

        @Override
        public Set<Aspect> getAspects() {
            return Set.of();
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            if (amount <= 0 || aspect == Aspect.EMPTY || level == null || level.isClientSide || isCut(side)) {
                return 0;
            }
            BlockPos from = worldPosition.relative(side);
            return simulate ? room(aspect, amount, from) : send(aspect, amount, from, null);
        }

        @Override
        public int extract(Aspect aspect, int amount, boolean simulate) {
            return 0;
        }
    }
}
