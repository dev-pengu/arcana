package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingGrid implements CraftingContainer {

    private static final int WIDTH = ArcaneCraftingTableBlockEntity.GRID_WIDTH;
    private static final int SIZE = ArcaneCraftingTableBlockEntity.GRID_SLOTS;

    private final IItemHandlerModifiable table;
    private final Runnable changed;

    public ArcaneCraftingGrid(IItemHandlerModifiable table, Runnable changed) {
        this.table = table;
        this.changed = changed;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return WIDTH;
    }

    @Override
    public List<ItemStack> getItems() {
        List<ItemStack> items = new ArrayList<>(SIZE);
        for (int slot = 0; slot < SIZE; slot++) {
            items.add(table.getStackInSlot(slot).copy());
        }
        return List.copyOf(items);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < SIZE; slot++) {
            if (!table.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < SIZE ? table.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack left = stack.copy();
        ItemStack taken = left.split(amount);
        setItem(slot, left);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        table.setStackInSlot(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        table.setStackInSlot(slot, stack);
        changed.run();
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < SIZE; slot++) {
            table.setStackInSlot(slot, ItemStack.EMPTY);
        }
        changed.run();
    }

    @Override
    public void fillStackedContents(StackedContents contents) {
        for (int slot = 0; slot < SIZE; slot++) {
            contents.accountSimpleStack(table.getStackInSlot(slot));
        }
    }
}
