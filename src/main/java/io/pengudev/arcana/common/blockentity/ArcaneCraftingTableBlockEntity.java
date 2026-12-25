package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int GRID_WIDTH = 3;
    public static final int GRID_SLOTS = GRID_WIDTH * GRID_WIDTH;
    public static final int DEVICE_SLOT = GRID_SLOTS;
    public static final int SLOTS = GRID_SLOTS + 1;

    /** The menus open on this table, told when its slots change so each shows what the grid now makes. */
    private final Set<ArcaneCraftingTableMenu> openMenus = Collections.newSetFromMap(new WeakHashMap<>());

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
            for (ArcaneCraftingTableMenu menu : List.copyOf(openMenus)) {
                menu.slotsChanged(null);
            }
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

    public void addListener(ArcaneCraftingTableMenu menu) {
        openMenus.add(menu);
    }

    public void removeListener(ArcaneCraftingTableMenu menu) {
        openMenus.remove(menu);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ArcaneCraftingTableMenu(containerId, playerInventory, this);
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
