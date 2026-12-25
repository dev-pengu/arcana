package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.common.wand.VisCosts;
import io.pengudev.arcana.recipe.ArcaneRecipe;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.google.common.base.Suppliers;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcaneCrafting {

    public static final Supplier<List<PrimalAspect>> PRIMALS = Suppliers.memoize(() -> List.of(
            ArcanaAspects.AIR, ArcanaAspects.WATER, ArcanaAspects.ORDER, ArcanaAspects.CHAOS, ArcanaAspects.EARTH,
            ArcanaAspects.FIRE));

    public static @Nullable ArcaneRecipe find(CraftingContainer grid, Level level, Player player) {
        for (ArcaneRecipe recipe : level.getRecipeManager().getRecipesFor(ArcanaRecipes.ARCANE_CRAFTING.get(), grid,
                level)) {
            if (knows(player, recipe)) {
                return recipe;
            }
        }
        return null;
    }

    public static boolean knows(Player player, ArcaneRecipe recipe) {
        for (ResourceLocation id : recipe.knowledge()) {
            Knowledge knowledge = ArcanaAPI.get().knowledge().get(id);
            if (knowledge == null || !ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge)) {
                return false;
            }
        }
        return true;
    }

    public static AspectList cost(Player player, ItemStack device, ArcaneRecipe recipe) {
        if (!ArcaneCraftingTableBlockEntity.isCraftingDevice(device)) {
            return recipe.visCost();
        }
        return VisCosts.discounted(device, player, recipe.visCost(), true);
    }

    public static AspectList held(ItemStack device) {
        if (!ArcaneCraftingTableBlockEntity.isCraftingDevice(device)) {
            return AspectList.EMPTY;
        }
        return device.getCapability(VisHandler.CAPABILITY).map(VisHandler::getVis).orElse(AspectList.EMPTY);
    }

    public static boolean canPay(Player player, ItemStack device, AspectList cost) {
        if (cost.isEmpty() || player.getAbilities().instabuild) {
            return true;
        }
        return ArcaneCraftingTableBlockEntity.isCraftingDevice(device) &&
                device.getCapability(VisHandler.CAPABILITY).map(vis -> vis.has(cost)).orElse(false);
    }

    public static boolean pay(Player player, ItemStack device, AspectList cost) {
        if (cost.isEmpty() || player.getAbilities().instabuild) {
            return true;
        }
        return ArcaneCraftingTableBlockEntity.isCraftingDevice(device) &&
                device.getCapability(VisHandler.CAPABILITY).map(vis -> vis.consume(cost)).orElse(false);
    }
}
