package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.alchemy.EssentiaTank;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AspectCrystallizerBlockEntity extends BlockEntity {

    public static final int CAPACITY = 64;

    private final EssentiaTank contents = new EssentiaTank(CAPACITY);
    private final LazyOptional<EssentiaHandler> handler = LazyOptional.of(Handler::new);
    private final ItemStackHandler pedestal = new ItemStackHandler(1) {

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isCatalyst(stack) || isCrystal(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (!isCatalyst(getStackInSlot(slot))) {
                progress = 0;
            }
            changed();
        }
    };
    private final LazyOptional<IItemHandler> automation = LazyOptional.of(Automation::new);
    @Getter
    private int progress;
    private float shownAmount;
    private float lastShownAmount;
    private boolean loaded;

    public AspectCrystallizerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public AspectCrystallizerBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ASPECT_CRYSTALLIZER.get(), pos, state);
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

    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(CustomTags.CRYSTALLIZATION_CATALYST);
    }

    public static boolean isCrystal(ItemStack stack) {
        return stack.is(ArcanaItems.ASPECT_CRYSTAL.get());
    }

    public ItemStack getItem() {
        return pedestal.getStackInSlot(0);
    }

    public void setItem(ItemStack stack) {
        pedestal.setStackInSlot(0, stack);
    }

    public boolean placeCatalyst(ItemStack held, boolean creative) {
        if (!getItem().isEmpty() || !isCatalyst(held)) {
            return false;
        }
        setItem(held.copyWithCount(1));
        if (!creative) {
            held.shrink(1);
        }
        return true;
    }

    public ItemStack takeItem() {
        return pedestal.extractItem(0, 1, false);
    }

    public void setContents(Aspect aspect, int amount) {
        contents.set(aspect, amount);
        changed();
    }

    public void release(BlockPos at) {
        if (level == null || contents.isEmpty()) {
            return;
        }
        TaintedGoo.release(level, at, AspectList.of(new AspectStack(contents.getAspect(), contents.getAmount())));
        contents.clear();
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  AspectCrystallizerBlockEntity crystallizer) {
        crystallizer.tick();
    }

    void tick() {
        if (!isCatalyst(getItem())) {
            return;
        }
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        if (contents.getAmount() < config.crystallizerEssentia) {
            return;
        }
        if (++progress < config.crystallizerTicks) {
            if (progress == 1) {
                changed();
            } else {
                setChanged();
            }
            return;
        }
        Aspect aspect = contents.getAspect();
        contents.take(config.crystallizerEssentia);
        progress = 0;
        setItem(ArcanaItems.ASPECT_CRYSTAL.get().of(aspect));
    }

    public boolean isWaiting() {
        return isCatalyst(getItem()) &&
                contents.getAmount() < ConfigModules.get(AlchemyConfig.class).crystallizerEssentia;
    }

    public float progressFraction() {
        return Math.min(1, (float) progress / ConfigModules.get(AlchemyConfig.class).crystallizerTicks);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state,
                                  AspectCrystallizerBlockEntity crystallizer) {
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        if (isCatalyst(crystallizer.getItem()) && crystallizer.getAmount() >= config.crystallizerEssentia &&
                crystallizer.progress > 0 && crystallizer.progress < config.crystallizerTicks) {
            crystallizer.progress++;
        }
        crystallizer.lastShownAmount = crystallizer.shownAmount;
        float gap = crystallizer.getAmount() - crystallizer.shownAmount;
        crystallizer.shownAmount = Math.abs(gap) < 0.05F ? crystallizer.getAmount() :
                crystallizer.shownAmount + gap * 0.25F;
    }

    public float shownFill(float partialTick) {
        return Mth.lerp(partialTick, lastShownAmount, shownAmount) / CAPACITY;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Contents", contents.save());
        tag.put("Item", pedestal.serializeNBT());
        tag.putInt("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        contents.load(tag.getCompound("Contents"));
        pedestal.deserializeNBT(tag.getCompound("Item"));
        progress = Math.max(0, tag.getInt("Progress"));
        if (!loaded) {
            shownAmount = lastShownAmount = contents.getAmount();
            loaded = true;
        }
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
        if (capability == EssentiaHandler.CAPABILITY && side != Direction.UP) {
            return handler.cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return automation.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        handler.invalidate();
        automation.invalidate();
    }

    private class Automation implements IItemHandler {

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return pedestal.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isCatalyst(stack) ? pedestal.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return isCrystal(pedestal.getStackInSlot(slot)) ? pedestal.extractItem(slot, amount, simulate) :
                    ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isCatalyst(stack);
        }
    }

    private class Handler implements EssentiaHandler {

        @Override
        public Set<Aspect> getAspects() {
            return contents.isEmpty() ? Set.of() : Set.of(contents.getAspect());
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            if (level == null || level.isClientSide || aspect == Aspect.EMPTY || amount <= 0) {
                return 0;
            }
            int added = Math.min(amount, contents.room(aspect));
            if (!simulate && added > 0) {
                contents.add(aspect, added);
                changed();
            }
            return added;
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
