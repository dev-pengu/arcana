package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The arcane crafting table's screen: the 3x3 grid, the device slot, the result and the player's inventory.
 * Ordinary crafting recipes work in it as at a crafting table, including the recipe book, which places
 * recipes in the grid as it does there. {@linkplain ArcaneRecipe Arcane recipes} the player knows come first:
 * one shows its result only while the device can pay its vis, and taking the result takes the vis.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingTableMenu extends RecipeBookMenu<CraftingContainer> {

    /** Where things are on the screen, from its top left corner. */
    public static final int GRID_X = 37, GRID_Y = 37, GRID_STEP = 23;
    public static final int DEVICE_X = 152, DEVICE_Y = 13;
    public static final int RESULT_X = 152, RESULT_Y = 60;
    public static final int INVENTORY_X = 8, INVENTORY_Y = 145, HOTBAR_Y = 203, SLOT_STEP = 18;

    public static final int RESULT_SLOT = 0;
    public static final int GRID_START = 1, GRID_END = GRID_START + ArcaneCraftingTableBlockEntity.GRID_SLOTS;
    public static final int DEVICE_SLOT = GRID_END;
    public static final int INVENTORY_START = DEVICE_SLOT + 1, HOTBAR_START = INVENTORY_START + 27,
            HOTBAR_END = HOTBAR_START + 9;

    private final ContainerLevelAccess access;
    private final Player player;
    @Getter
    private final ArcaneCraftingGrid grid;
    private final ResultContainer result = new ResultContainer();
    private final IItemHandlerModifiable tableSlots;
    private final @Nullable ArcaneCraftingTableBlockEntity table;

    /** On the client, from the opening packet. */
    public ArcaneCraftingTableMenu(MenuType<?> type, int containerId, Inventory playerInventory,
                                   FriendlyByteBuf buf) {
        this(type, containerId, playerInventory, new ItemStackHandler(ArcaneCraftingTableBlockEntity.SLOTS),
                ContainerLevelAccess.NULL, null);
    }

    /** On the server, for a table in the world. */
    public ArcaneCraftingTableMenu(int containerId, Inventory playerInventory, ArcaneCraftingTableBlockEntity table) {
        this(ArcanaMenus.ARCANE_CRAFTING_TABLE.get(), containerId, playerInventory, table.getInventory(),
                ContainerLevelAccess.create(table.getLevel(), table.getBlockPos()), table);
    }

    private ArcaneCraftingTableMenu(MenuType<?> type, int containerId, Inventory playerInventory,
                                    IItemHandlerModifiable slots, ContainerLevelAccess access,
                                    @Nullable ArcaneCraftingTableBlockEntity table) {
        super(type, containerId);
        this.access = access;
        this.player = playerInventory.player;
        this.table = table;
        this.tableSlots = slots;
        this.grid = new ArcaneCraftingGrid(slots, () -> slotsChanged(null));
        addSlot(new ArcaneResultSlot(player, grid, result, RESULT_X, RESULT_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(grid, row * 3 + column, GRID_X + column * GRID_STEP, GRID_Y + row * GRID_STEP));
            }
        }
        addSlot(new SlotItemHandler(slots, ArcaneCraftingTableBlockEntity.DEVICE_SLOT, DEVICE_X, DEVICE_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, INVENTORY_X + column * SLOT_STEP,
                        INVENTORY_Y + row * SLOT_STEP));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, INVENTORY_X + column * SLOT_STEP, HOTBAR_Y));
        }
        if (table != null) {
            table.addListener(this);
        }
        updateResult();
    }

    @Override
    public void slotsChanged(@Nullable Container container) {
        updateResult();
    }

    private void updateResult() {
        access.execute((level, pos) -> {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
            ItemStack made = craft(level);
            result.setItem(0, made);
            setRemoteSlot(RESULT_SLOT, made);
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(),
                    RESULT_SLOT, made));
        });
    }

    public ItemStack device() {
        return tableSlots.getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT);
    }

    public @Nullable ArcaneRecipe arcaneRecipe() {
        return ArcaneCrafting.find(grid, player.level(), player);
    }

    private ItemStack craft(Level level) {
        ArcaneRecipe arcane = arcaneRecipe();
        if (arcane != null) {
            if (!ArcaneCrafting.canPay(player, device(), ArcaneCrafting.cost(player, device(), arcane))) {
                return ItemStack.EMPTY;
            }
            result.setRecipeUsed(null);
            return arcane.assemble(grid, level.registryAccess());
        }
        Optional<CraftingRecipe> recipe = level.getServer() == null ? Optional.empty() :
                level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        if (recipe.isEmpty() || !result.setRecipeUsed(level, (ServerPlayer) player, recipe.get())) {
            return ItemStack.EMPTY;
        }
        ItemStack made = recipe.get().assemble(grid, level.registryAccess());
        return made.isItemEnabled(level.enabledFeatures()) ? made : ItemStack.EMPTY;
    }

    @Override
    public void fillCraftSlotsStackedContents(StackedContents contents) {
        grid.fillStackedContents(contents);
    }

    @Override
    public void clearCraftingContent() {
        grid.clearContent();
        result.clearContent();
    }

    @Override
    public boolean recipeMatches(Recipe<? super CraftingContainer> recipe) {
        return recipe.matches(grid, player.level());
    }

    @Override
    public int getResultSlotIndex() {
        return RESULT_SLOT;
    }

    @Override
    public int getGridWidth() {
        return grid.getWidth();
    }

    @Override
    public int getGridHeight() {
        return grid.getHeight();
    }

    @Override
    public int getSize() {
        return GRID_END;
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    public boolean shouldMoveToInventory(int slot) {
        return slot != RESULT_SLOT;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (table != null) {
            table.removeListener(this);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT_SLOT) {
            access.execute((level, pos) -> stack.getItem().onCraftedBy(stack, level, player));
            if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index < INVENTORY_START) {
            if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (ArcaneCraftingTableBlockEntity.isCraftingDevice(stack) &&
                !slots.get(DEVICE_SLOT).hasItem()) {
                    if (!moveItemStackTo(stack, DEVICE_SLOT, DEVICE_SLOT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else
            if (!moveItemStackTo(stack, GRID_START, GRID_END, false)) {
                if (index < HOTBAR_START) {
                    if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false)) {
                    return ItemStack.EMPTY;
                }
            }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        if (index == RESULT_SLOT) {
            player.drop(stack, false);
        }
        return original;
    }

    private class ArcaneResultSlot extends ResultSlot {

        private final Player player;

        ArcaneResultSlot(Player player, CraftingContainer grid, ResultContainer result, int x, int y) {
            super(player, grid, result, 0, x, y);
            this.player = player;
        }

        @Override
        public void onTake(Player taker, ItemStack stack) {
            ArcaneRecipe recipe = arcaneRecipe();
            if (recipe == null) {
                super.onTake(taker, stack);
                return;
            }
            checkTakeAchievements(stack);
            if (!player.level().isClientSide) {
                ItemStack device = device().copy();
                ArcaneCrafting.pay(player, device, ArcaneCrafting.cost(player, device, recipe));
                tableSlots.setStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT, device);
            }
            ForgeHooks.setCraftingPlayer(taker);
            NonNullList<ItemStack> remaining = recipe.getRemainingItems(grid);
            ForgeHooks.setCraftingPlayer(null);
            for (int slot = 0; slot < remaining.size(); slot++) {
                ItemStack inGrid = grid.getItem(slot);
                ItemStack left = remaining.get(slot);
                if (!inGrid.isEmpty()) {
                    grid.removeItem(slot, 1);
                    inGrid = grid.getItem(slot);
                }
                if (left.isEmpty()) {
                    continue;
                }
                if (inGrid.isEmpty()) {
                    grid.setItem(slot, left);
                } else if (ItemStack.isSameItemSameTags(inGrid, left)) {
                    left.grow(inGrid.getCount());
                    grid.setItem(slot, left);
                } else if (!taker.getInventory().add(left)) {
                    taker.drop(left, false);
                }
            }
        }
    }
}
