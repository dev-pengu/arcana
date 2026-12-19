package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.common.research.puzzle.Hex;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;
import io.pengudev.arcana.server.research.ResearchPointsManager;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ResearchTableMenu extends AbstractContainerMenu {

    public static final int TOOLS_X = 137, NOTE_X = 155, TABLE_SLOTS_Y = 11;
    public static final int HOTBAR_X = 79, INVENTORY_X = 139, INVENTORY_Y = 219, SLOT_STEP = 18;

    private static final int TABLE_SLOTS = ResearchTableBlockEntity.SLOTS;
    private static final int PLAYER_SLOTS = 36;

    /** What a player does to the note's puzzle, sent from the screen. */
    public enum Action {
        PLACE,
        CLEAR,
        COMBINE
    }

    private final ContainerLevelAccess access;
    private final IItemHandlerModifiable table;
    @Getter
    private final BlockPos pos;

    public ResearchTableMenu(MenuType<?> type, int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(type, containerId, playerInventory, new ItemStackHandler(TABLE_SLOTS), ContainerLevelAccess.NULL,
                buf.readBlockPos());
    }

    public ResearchTableMenu(int containerId, Inventory playerInventory, IItemHandlerModifiable table,
                             ContainerLevelAccess access, BlockPos pos) {
        this(ArcanaMenus.RESEARCH_TABLE.get(), containerId, playerInventory, table, access, pos);
    }

    private ResearchTableMenu(MenuType<?> type, int containerId, Inventory playerInventory,
                              IItemHandlerModifiable table, ContainerLevelAccess access, BlockPos pos) {
        super(type, containerId);
        this.access = access;
        this.table = table;
        this.pos = pos;
        addSlot(new TableSlot(table, ResearchTableBlockEntity.TOOLS_SLOT, TOOLS_X, TABLE_SLOTS_Y));
        addSlot(new TableSlot(table, ResearchTableBlockEntity.NOTE_SLOT, NOTE_X, TABLE_SLOTS_Y));
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(playerInventory, i, HOTBAR_X + i % 3 * SLOT_STEP, INVENTORY_Y + i / 3 * SLOT_STEP));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, INVENTORY_X + column * SLOT_STEP,
                        INVENTORY_Y + row * SLOT_STEP));
            }
        }
    }

    public ItemStack note() {
        return table.getStackInSlot(ResearchTableBlockEntity.NOTE_SLOT);
    }

    public ItemStack tools() {
        return table.getStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT);
    }

    public static boolean hasInk(Player player, ItemStack tools) {
        return player.getAbilities().instabuild || ScribingToolsItem.ink(tools) > 0;
    }

    public void perform(ServerPlayer player, Action action, Hex hex, @Nullable Aspect aspect, int count) {
        if (action == Action.COMBINE) {
            if (aspect instanceof CombinationAspect combination && count > 0) {
                ResearchPointsManager.combine(player, combination.parts().left().get(),
                        combination.parts().right().get(), count);
            }
            return;
        }
        ItemStack note = note();
        NotePuzzle puzzle = note.is(ArcanaItems.RESEARCH_NOTE.get()) ? ResearchNoteItem.puzzle(note) : null;
        ResourceLocation knowledge = ResearchNoteItem.knowledge(note);
        if (puzzle == null || knowledge == null) {
            return;
        }
        boolean creative = player.getAbilities().instabuild;
        NotePuzzle next;
        if (action == Action.PLACE) {
            if (aspect == null || aspect.id() == null || !puzzle.canPlace(hex) || !hasInk(player, tools())) {
                return;
            }
            if (!creative) {
                if (!ResearchPointsManager.isDiscovered(player, aspect) ||
                        ResearchPointsManager.get(player, aspect) < 1) {
                    return;
                }
                ResearchPointsManager.remove(player, aspect, 1);
                ItemStack tools = tools().copy();
                ScribingToolsItem.useInk(tools, 1);
                table.setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT, tools);
            }
            next = puzzle.place(hex, aspect);
            player.playNotifySound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.4F, 1.4F);
        } else {
            Aspect placed = puzzle.placed().get(hex);
            if (placed == null) {
                return;
            }
            if (!creative) {
                ResearchPointsManager.add(player, placed, 1);
            }
            next = puzzle.clear(hex);
            player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6F, 1.0F);
        }
        if (next.isSolved()) {
            table.setStackInSlot(ResearchTableBlockEntity.NOTE_SLOT, ResearchNotes.completed(knowledge));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        } else {
            ItemStack updated = note.copy();
            ResearchNoteItem.setPuzzle(updated, next);
            table.setStackInSlot(ResearchTableBlockEntity.NOTE_SLOT, updated);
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
        if (index < TABLE_SLOTS) {
            if (!moveItemStackTo(stack, TABLE_SLOTS, TABLE_SLOTS + PLAYER_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, TABLE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ArcanaBlocks.RESEARCH_TABLE.get());
    }

    private static class TableSlot extends SlotItemHandler {

        TableSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return ResearchTableBlockEntity.isItemValid(getSlotIndex(), stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    }
}
