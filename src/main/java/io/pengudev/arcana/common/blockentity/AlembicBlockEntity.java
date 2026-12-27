package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.alchemy.EssentiaTank;
import io.pengudev.arcana.common.block.AlembicBlock;
import io.pengudev.arcana.common.menu.AlembicMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlembicBlockEntity extends BlockEntity implements MenuProvider {

    public static final int CAPACITY = 50;
    public static final int TANK_VARIANTS = 5;

    @Getter
    private int tankVariant;
    private final EssentiaTank contents = new EssentiaTank(CAPACITY);
    @Getter
    private Aspect filter = Aspect.EMPTY;
    private final LazyOptional<EssentiaHandler> sides = LazyOptional.of(Sides::new);
    private int transferCooldown;
    /** Which side it tries first next push, so pipes on each side take turns. */
    private int nextSide;

    public AlembicBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        tankVariant = ThreadLocalRandom.current().nextInt(TANK_VARIANTS);
    }

    public AlembicBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ALEMBIC.get(), pos, state);
    }

    public Aspect getAspect() {
        return contents.getAspect();
    }

    public int getAmount() {
        return contents.getAmount();
    }

    public boolean isEmpty() {
        return contents.isEmpty();
    }

    public boolean isLocked() {
        return filter != Aspect.EMPTY;
    }

    public int room(Aspect aspect) {
        return isLocked() && filter != aspect ? 0 : contents.room(aspect);
    }

    public int fill(Aspect aspect, int amount) {
        int added = contents.add(aspect, Math.min(amount, room(aspect)));
        if (added > 0) {
            changed();
        }
        return added;
    }

    public void setContents(Aspect aspect, int amount) {
        contents.set(aspect, amount);
        changed();
    }

    public boolean toggleLock() {
        if (isLocked()) {
            filter = Aspect.EMPTY;
        } else if (!contents.isEmpty()) {
            filter = contents.getAspect();
        } else {
            return false;
        }
        changed();
        return true;
    }

    public boolean setFilter(Aspect aspect) {
        if (isLocked() || !contents.isEmpty() || aspect == Aspect.EMPTY) {
            return false;
        }
        filter = aspect;
        changed();
        return true;
    }

    public BlockPos aboveStack() {
        BlockPos at = worldPosition.above();
        while (level != null && level.getBlockState(at).getBlock() instanceof AlembicBlock) {
            at = at.above();
        }
        return at;
    }

    public void release(BlockPos at) {
        if (level == null || contents.isEmpty()) {
            return;
        }
        TaintedGoo.release(level, at, AspectList.of(new AspectStack(contents.getAspect(), contents.getAmount())));
        contents.clear();
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AlembicBlockEntity alembic) {
        alembic.tick();
    }

    void tick() {
        if (contents.isEmpty() || --transferCooldown > 0) {
            return;
        }
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        transferCooldown = config.alembicTransferTicks;
        push(config.alembicTransferAmount);
    }

    void push(int amount) {
        if (level == null) {
            return;
        }
        for (int i = 0; i < 4 && !contents.isEmpty(); i++) {
            Direction side = Direction.from2DDataValue((nextSide + i) % 4);
            BlockEntity next = level.getBlockEntity(worldPosition.relative(side));
            if (next == null || next instanceof AlembicBlockEntity) {
                continue;
            }
            Aspect aspect = contents.getAspect();
            int offered = Math.min(amount, contents.getAmount());
            int taken = next.getCapability(EssentiaHandler.CAPABILITY, side.getOpposite())
                    .map(handler -> handler.insert(aspect, offered, false)).orElse(0);
            if (taken > 0) {
                contents.take(taken);
                nextSide = (nextSide + i + 1) % 4;
                changed();
                return;
            }
        }
    }

    public void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AlembicMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Tank", tankVariant);
        tag.put("Contents", contents.save());
        ResourceLocation filterId = filter.id();
        if (isLocked() && filterId != null) {
            tag.putString("Filter", filterId.toString());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Tank")) {
            tankVariant = Math.floorMod(tag.getInt("Tank"), TANK_VARIANTS);
        }
        contents.load(tag.getCompound("Contents"));
        ResourceLocation filterId = tag.contains("Filter", Tag.TAG_STRING) ?
                ResourceLocation.tryParse(tag.getString("Filter")) : null;
        Aspect read = filterId == null ? null : ArcanaAPI.get().aspect().get(filterId);
        filter = read == null ? Aspect.EMPTY : read;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == EssentiaHandler.CAPABILITY && side != null && side.getAxis().isHorizontal()) {
            return sides.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        sides.invalidate();
    }

    private class Sides implements EssentiaHandler {

        @Override
        public Set<Aspect> getAspects() {
            return contents.isEmpty() ? Set.of() : Set.of(contents.getAspect());
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extract(Aspect aspect, int amount, boolean simulate) {
            if (level == null || level.isClientSide || contents.isEmpty() || contents.getAspect() != aspect) {
                return 0;
            }
            int taken = Math.min(amount, contents.getAmount());
            if (!simulate && taken > 0) {
                contents.take(taken);
                changed();
            }
            return taken;
        }
    }
}
