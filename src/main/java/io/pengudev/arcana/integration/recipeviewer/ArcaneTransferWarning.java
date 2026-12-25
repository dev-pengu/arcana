package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * What the recipe viewers' fill button warns when the arcane crafting table can't pay for a recipe: there's no
 * device in it, or the device holds too little of some primal. The grid can still be filled, so the device can
 * go in, or be charged, afterwards.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcaneTransferWarning {

    public static final int BUTTON_COLOR = 0x80FFA500;

    public static List<Component> of(ArcaneCraftingTableMenu menu, ArcaneRecipe recipe, Player player) {
        ItemStack device = menu.device();
        AspectList cost = ArcaneCrafting.cost(player, device, recipe);
        if (ArcaneCrafting.canPay(player, device, cost)) {
            return List.of();
        }
        if (!ArcaneCraftingTableBlockEntity.isCraftingDevice(device)) {
            return List.of(WandText.ARCANE_NO_DEVICE.get().withStyle(ChatFormatting.RED));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(WandText.ARCANE_NOT_ENOUGH_VIS.get().withStyle(ChatFormatting.RED));
        AspectList held = ArcaneCrafting.held(device);
        for (PrimalAspect primal : ArcaneCrafting.PRIMALS.get()) {
            float missing = cost.get(primal) - held.get(primal);
            if (missing > 0) {
                lines.add(WandText.ARCANE_VIS_SHORT.get(AspectDisplay.name(primal),
                        RecipeViewerAspects.formatAmount(missing)).withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }
}
