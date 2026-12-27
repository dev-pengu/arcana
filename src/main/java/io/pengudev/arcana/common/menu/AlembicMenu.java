package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.alchemy.AspectButtons;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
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

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/** The alembic's screen: its tank, which it syncs, and the player's inventory. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlembicMenu extends AbstractContainerMenu {

    public static final int SLOT_STEP = 18;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 140;
    public static final int HOTBAR_Y = 198;
    /** Its aspect and filter, each as its {@link AspectButtons} number plus one (0 for none), and its amount. */
    private static final int DATA = 3;

    private final ContainerLevelAccess access;
    private final @Nullable Block block;
    /** Which tank sprite to draw, see {@link AlembicBlockEntity#getTankVariant()}. */
    @Getter
    private final int tank;
    private final ContainerData data;

    public AlembicMenu(MenuType<?> type, int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(type, containerId, playerInventory, ContainerLevelAccess.NULL, null, buf.readVarInt(),
                new SimpleContainerData(DATA));
    }

    public AlembicMenu(int containerId, Inventory playerInventory, AlembicBlockEntity alembic) {
        this(ArcanaMenus.ALEMBIC.get(), containerId, playerInventory,
                ContainerLevelAccess.create(Objects.requireNonNull(alembic.getLevel()), alembic.getBlockPos()),
                alembic.getBlockState().getBlock(), alembic.getTankVariant(), new AlembicData(alembic));
    }

    private AlembicMenu(MenuType<?> type, int containerId, Inventory playerInventory, ContainerLevelAccess access,
                        @Nullable Block block, int tank, ContainerData data) {
        super(type, containerId);
        this.data = data;
        addDataSlots(data);
        this.access = access;
        this.block = block;
        this.tank = Math.floorMod(tank, AlembicBlockEntity.TANK_VARIANTS);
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

    /** Writes what the client's menu reads when the screen opens. */
    public static Consumer<FriendlyByteBuf> opening(AlembicBlockEntity alembic) {
        return buf -> buf.writeVarInt(alembic.getTankVariant());
    }

    /** What it holds, as of the last sync: {@link Aspect#EMPTY} for nothing. */
    public Aspect aspect() {
        return aspectAt(0);
    }

    /** What it's locked to, as of the last sync: {@link Aspect#EMPTY} if it isn't. */
    public Aspect filter() {
        return aspectAt(1);
    }

    /** How much it holds, as of the last sync. */
    public int amount() {
        return data.get(2);
    }

    public boolean isLocked() {
        return filter() != Aspect.EMPTY;
    }

    /** Whether it takes a filter from a recipe viewer: only while empty and unlocked. */
    public boolean takesFilter() {
        return amount() <= 0 && !isLocked();
    }

    private Aspect aspectAt(int index) {
        Aspect aspect = AspectButtons.byIndex(data.get(index) - 1);
        return aspect == null ? Aspect.EMPTY : aspect;
    }

    /** The button that locks the alembic to the aspect it holds, or unlocks it. */
    public static final int TOGGLE_LOCK_BUTTON = 0;
    /**
     * Buttons from here on lock an empty, unlocked alembic to an aspect: this plus its {@link AspectButtons} number.
     */
    public static final int FIRST_FILTER_BUTTON = 1;

    /** The button that locks it to an aspect, or -1 if there is none. */
    public static int filterButton(Aspect aspect) {
        int index = AspectButtons.indexOf(aspect);
        return index < 0 ? -1 : FIRST_FILTER_BUTTON + index;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        Aspect filter = button >= FIRST_FILTER_BUTTON ? AspectButtons.byIndex(button - FIRST_FILTER_BUTTON) : null;
        if (button != TOGGLE_LOCK_BUTTON && filter == null) {
            return false;
        }
        access.execute((level, at) -> {
            if (level.getBlockEntity(at) instanceof AlembicBlockEntity alembic) {
                if (filter == null) {
                    alembic.toggleLock();
                } else {
                    alembic.setFilter(filter);
                }
            }
        });
        return true;
    }

    private record AlembicData(AlembicBlockEntity alembic) implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> alembic.isEmpty() ? 0 : AspectButtons.indexOf(alembic.getAspect()) + 1;
                case 1 -> alembic.isLocked() ? AspectButtons.indexOf(alembic.getFilter()) + 1 : 0;
                default -> alembic.getAmount();
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return block == null || stillValid(access, player, block);
    }
}
