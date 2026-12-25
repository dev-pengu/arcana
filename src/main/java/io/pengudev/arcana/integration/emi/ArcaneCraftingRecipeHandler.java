package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.integration.recipeviewer.ArcaneTransferWarning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fills the arcane crafting table's grid from the player's inventory, with an arcane recipe or, as the table
 * makes them too, an ordinary crafting one. The fill button warns when the device in the table can't pay for an
 * arcane recipe.
 */
public class ArcaneCraftingRecipeHandler implements StandardRecipeHandler<ArcaneCraftingTableMenu> {

    @Override
    public List<Slot> getInputSources(ArcaneCraftingTableMenu menu) {
        return menu.slots.subList(ArcaneCraftingTableMenu.GRID_START, ArcaneCraftingTableMenu.HOTBAR_END).stream()
                .filter(slot -> slot.index != ArcaneCraftingTableMenu.DEVICE_SLOT)
                .toList();
    }

    @Override
    public List<Slot> getCraftingSlots(ArcaneCraftingTableMenu menu) {
        return menu.slots.subList(ArcaneCraftingTableMenu.GRID_START, ArcaneCraftingTableMenu.GRID_END);
    }

    @Override
    public @Nullable Slot getOutputSlot(ArcaneCraftingTableMenu menu) {
        return menu.slots.get(ArcaneCraftingTableMenu.RESULT_SLOT);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe,
                                                   EmiCraftContext<ArcaneCraftingTableMenu> context) {
        List<ClientTooltipComponent> tooltip = new ArrayList<>(StandardRecipeHandler.super.getTooltip(recipe,
                context));
        Player player = Minecraft.getInstance().player;
        if (recipe instanceof ArcaneCraftingEmiRecipe arcane && player != null) {
            ArcaneTransferWarning.of(context.getScreenHandler(), arcane.view().recipe(), player)
                    .forEach(line -> tooltip.add(ClientTooltipComponent.create(line.getVisualOrderText())));
        }
        return tooltip;
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        if (recipe instanceof ArcaneCraftingEmiRecipe arcane) {
            return !arcane.view().locked();
        }
        return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING && recipe.supportsRecipeTree();
    }
}
