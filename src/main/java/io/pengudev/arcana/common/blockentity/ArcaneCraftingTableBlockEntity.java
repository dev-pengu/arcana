package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingTableBlockEntity extends BlockEntity {

    public static final int GRID_WIDTH = 3;
    public static final int GRID_SLOTS = GRID_WIDTH * GRID_WIDTH;
    public static final int DEVICE_SLOT = GRID_SLOTS;
    public static final int SLOTS = GRID_SLOTS + 1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != DEVICE_SLOT || isCraftingDevice(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == DEVICE_SLOT ? 1 : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public ArcaneCraftingTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ArcaneCraftingTableBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ARCANE_CRAFTING_TABLE.get(), pos, state);
    }

    public static boolean isCraftingDevice(ItemStack stack) {
        return stack.getItem() instanceof MagicDevice device && device.canCraft();
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public void dropContents() {
        if (level == null) {
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
    }
}
