package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneTransferWarning;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Fills the arcane crafting table's grid from the player's inventory with an arcane recipe's items. JEI's basic
 * handler does the moving, given only the recipe's grid slots: the vis is paid by the device in the table, not
 * taken from the inventory. When the device in the table can't pay, the button warns so, but still fills the grid.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingTransferHandler
                                           implements
                                           IRecipeTransferHandler<ArcaneCraftingTableMenu, ArcaneRecipeView> {

    private final IRecipeTransferHandlerHelper helper;
    private final IRecipeTransferHandler<ArcaneCraftingTableMenu, ArcaneRecipeView> items;

    public ArcaneCraftingTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
        this.items = helper.createUnregisteredRecipeTransferHandler(helper.createBasicRecipeTransferInfo(
                ArcaneCraftingTableMenu.class, ArcanaMenus.ARCANE_CRAFTING_TABLE.get(), ArcaneCraftingCategory.TYPE,
                ArcaneCraftingTableMenu.GRID_START, ArcaneCraftingTableMenu.GRID_END -
                        ArcaneCraftingTableMenu.GRID_START,
                ArcaneCraftingTableMenu.INVENTORY_START, ArcaneCraftingTableMenu.HOTBAR_END -
                        ArcaneCraftingTableMenu.INVENTORY_START));
    }

    @Override
    public Class<? extends ArcaneCraftingTableMenu> getContainerClass() {
        return ArcaneCraftingTableMenu.class;
    }

    @Override
    public Optional<MenuType<ArcaneCraftingTableMenu>> getMenuType() {
        return Optional.of(ArcanaMenus.ARCANE_CRAFTING_TABLE.get());
    }

    @Override
    public RecipeType<ArcaneRecipeView> getRecipeType() {
        return ArcaneCraftingCategory.TYPE;
    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(ArcaneCraftingTableMenu container, ArcaneRecipeView recipe,
                                                         IRecipeSlotsView recipeSlots, Player player,
                                                         boolean maxTransfer, boolean doTransfer) {
        if (recipe.locked()) {
            return helper.createInternalError();
        }
        IRecipeSlotsView grid = helper.createRecipeSlotsView(recipeSlots.getSlotViews().stream()
                .filter(slot -> slot.getIngredients(AspectIngredient.TYPE).findAny().isEmpty())
                .toList());
        IRecipeTransferError error = items.transferRecipe(container, recipe, grid, player, maxTransfer, doTransfer);
        if (error != null || doTransfer) {
            return error;
        }
        List<Component> warning = ArcaneTransferWarning.of(container, recipe.recipe(), player);
        return warning.isEmpty() ? null : new VisWarning(warning);
    }

    private record VisWarning(List<Component> lines) implements IRecipeTransferError {

        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            return ArcaneTransferWarning.BUTTON_COLOR;
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.addAll(lines);
        }
    }
}
