package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.AthanorBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaMenus;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AthanorMenu extends AbstractContainerMenu {

    public static final int FRAME_WIDTH = 199;
    public static final int FRAME_HEIGHT = 140;
    public static final int LABEL_Y = 7;
    public static final int TOP_Y = 18;
    public static final int WATER_X = 9;
    public static final int GAUGE_X = 37;
    public static final int FUEL_X = GAUGE_X + 6;
    public static final int FUEL_Y = TOP_Y + 61;
    public static final int WIDGET_X = 71;
    public static final int INPUT_WIDGET_Y = TOP_Y;
    public static final int FILTER_WIDGET_Y = 72;
    public static final int FILTER_LABEL_Y = 62;
    public static final int SLOT_X = WIDGET_X + 6;
    public static final int INPUT_Y = INPUT_WIDGET_Y + 6;
    public static final int FILTER_Y = FILTER_WIDGET_Y + 6;
    public static final int PROGRESS_ARROW_X = 102;
    public static final int PROGRESS_ARROW_Y = TOP_Y;
    public static final int ESSENTIA_POOL_X = 134;
    public static final int JAR_WIDGET_X = 162;
    public static final int JAR_WIDGET_Y = TOP_Y;
    public static final int JAR_X = JAR_WIDGET_X + 6;
    public static final int JAR_Y = JAR_WIDGET_Y + 6;
    public static final int VENT_X = GAUGE_X;
    public static final int VENT_Y = 112;
    public static final int VENT_WIDTH = 62;
    public static final int VENT_HEIGHT = 20;
    public static final int MACHINE_SLOTS = 4;
    public static final int SLOT_STEP = 18;
    public static final int INVENTORY_LEFT = (FRAME_WIDTH - 176) / 2;
    public static final int INVENTORY_X = INVENTORY_LEFT + 8;
    public static final int INVENTORY_Y = FRAME_HEIGHT + 9;
    public static final int HOTBAR_Y = FRAME_HEIGHT + 67;
    public static final int BURN_SCALE = 1000;

    private final ContainerLevelAccess access;
    private final @Nullable Block block;
    private final ContainerData data;
    private static final int DATA = 5;
    private final @Nullable AthanorBlockEntity athanor;

    public AthanorMenu(MenuType<?> type, int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(type, containerId, playerInventory, new AthanorSlots(), ContainerLevelAccess.NULL, null,
                new SimpleContainerData(DATA),
                playerInventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof AthanorBlockEntity found ?
                        found : null);
    }

    public AthanorMenu(int containerId, Inventory playerInventory, AthanorBlockEntity athanor) {
        this(ArcanaMenus.ATHANOR.get(), containerId, playerInventory, athanor.getInventory(),
                ContainerLevelAccess.create(Objects.requireNonNull(athanor.getLevel()), athanor.getBlockPos()),
                athanor.getBlockState().getBlock(), new BurnData(athanor), athanor);
    }

    private AthanorMenu(MenuType<?> type, int containerId, Inventory playerInventory, IItemHandler slots,
                        ContainerLevelAccess access, @Nullable Block block, ContainerData data,
                        @Nullable AthanorBlockEntity athanor) {
        super(type, containerId);
        this.athanor = athanor;
        this.access = access;
        this.block = block;
        this.data = data;
        addDataSlots(data);
        addSlot(new SlotItemHandler(slots, AthanorBlockEntity.FUEL_SLOT, FUEL_X, FUEL_Y));
        addSlot(new SlotItemHandler(slots, AthanorBlockEntity.INPUT_SLOT, SLOT_X, INPUT_Y));
        addSlot(new SlotItemHandler(slots, AthanorBlockEntity.FILTER_SLOT, SLOT_X, FILTER_Y));
        addSlot(new SlotItemHandler(slots, AthanorBlockEntity.JAR_SLOT, JAR_X, JAR_Y));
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

    /** How much of the burning piece is left, from 0 to 1, as of the last sync. */
    public float burnLeft() {
        return data.get(0) / (float) BURN_SCALE;
    }

    /** How far the item is digested, from 0 to 1, as of the last sync. */
    public float progress() {
        return data.get(1) / (float) BURN_SCALE;
    }

    /** Millibuckets of water, as of the last sync. */
    public int water() {
        return data.get(2);
    }

    /** Whether it vents essentia with nowhere to go, as of the last sync. */
    public boolean venting() {
        return data.get(3) != 0;
    }

    /** How many units the pool holds, as of the last sync. */
    public int capacity() {
        return data.get(4);
    }

    /** What's in the pool, oldest aspect first. */
    public Map<Aspect, Integer> pool() {
        return athanor == null ? Map.of() : athanor.getPool();
    }

    /** The aspect being pushed into the alembics, or {@link Aspect#EMPTY}. */
    public Aspect pushing() {
        return athanor == null ? Aspect.EMPTY : athanor.getPushing();
    }

    public static final int TOGGLE_VENTING_BUTTON = 0;

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != TOGGLE_VENTING_BUTTON) {
            return false;
        }
        access.execute((level, at) -> {
            if (level.getBlockEntity(at) instanceof AthanorBlockEntity athanor) {
                athanor.setVenting(!athanor.isVenting());
            }
        });
        return true;
    }

    private record BurnData(AthanorBlockEntity athanor) implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> fraction(athanor.getBurnTicks(), athanor.getMaxBurnTicks());
                case 1 -> fraction(athanor.getProgress(), athanor.operationTicks());
                case 2 -> athanor.getWater();
                case 3 -> athanor.isVenting() ? 1 : 0;
                default -> athanor.capacity();
            };
        }

        private static int fraction(int part, int whole) {
            return whole <= 0 ? 0 : (int) Math.min(BURN_SCALE, (long) part * BURN_SCALE / whole);
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    }

    private static final class AthanorSlots extends ItemStackHandler {

        AthanorSlots() {
            super(AthanorBlockEntity.SLOTS);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return AthanorBlockEntity.accepts(slot, stack, getStackInSlot(AthanorBlockEntity.FILTER_SLOT),
                    getStackInSlot(AthanorBlockEntity.JAR_SLOT));
        }

        @Override
        public int getSlotLimit(int slot) {
            return AthanorBlockEntity.slotLimit(slot);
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
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) {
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
