package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaMenus;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPumpMenu extends AbstractContainerMenu {

    public static final int FILTER_X = 44;
    public static final int UPGRADE_X = 98;
    public static final int SLOT_Y = 35;
    public static final int SLOT_STEP = 18;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final ContainerLevelAccess access;
    private final @Nullable Block block;

    public EssentiaPumpMenu(MenuType<?> type, int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(type, containerId, playerInventory, new PumpSlots(), ContainerLevelAccess.NULL, null);
    }

    public EssentiaPumpMenu(int containerId, Inventory playerInventory, EssentiaPumpBlockEntity pump) {
        this(ArcanaMenus.ESSENTIA_PUMP.get(), containerId, playerInventory, pump.getInventory(),
                ContainerLevelAccess.create(pump.getLevel(), pump.getBlockPos()),
                pump.getBlockState().getBlock());
    }

    private EssentiaPumpMenu(MenuType<?> type, int containerId, Inventory playerInventory, IItemHandler slots,
                             ContainerLevelAccess access, @Nullable Block block) {
        super(type, containerId);
        this.access = access;
        this.block = block;
        addSlot(new SlotItemHandler(slots, EssentiaPumpBlockEntity.FILTER_SLOT, FILTER_X, SLOT_Y));
        for (int i = 0; i < EssentiaPumpBlockEntity.SLOTS - EssentiaPumpBlockEntity.FIRST_UPGRADE_SLOT; i++) {
            addSlot(new SlotItemHandler(slots, EssentiaPumpBlockEntity.FIRST_UPGRADE_SLOT + i,
                    UPGRADE_X + i * SLOT_STEP, SLOT_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, INVENTORY_X + column * SLOT_STEP,
                        INVENTORY_Y + row * SLOT_STEP));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, INVENTORY_X + column * SLOT_STEP, HOTBAR_Y));
        }
    }

    private static final class PumpSlots extends ItemStackHandler {

        PumpSlots() {
            super(EssentiaPumpBlockEntity.SLOTS);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return EssentiaPumpBlockEntity.isValidFor(slot, stack, this);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int pumpSlots = EssentiaPumpBlockEntity.SLOTS;
        if (index < pumpSlots) {
            if (!moveItemStackTo(stack, pumpSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, pumpSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
    }

    @Override
    public boolean stillValid(Player player) {
        return block == null || stillValid(access, player, block);
    }
}
