package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.common.crafting.IShapedRecipe;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** An arcane shaped recipe; it is shaped like the recipe it wraps, for anything placing or drawing its grid. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneShapedRecipe extends WrappedArcaneRecipe<ShapedRecipe> implements IShapedRecipe<CraftingContainer> {

    public ArcaneShapedRecipe(ShapedRecipe crafting, AspectList visCost, List<ResourceLocation> knowledge) {
        super(crafting, visCost, knowledge);
    }

    @Override
    public int getRecipeWidth() {
        return crafting().getRecipeWidth();
    }

    @Override
    public int getRecipeHeight() {
        return crafting().getRecipeHeight();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ArcanaRecipes.ARCANE_SHAPED.get();
    }
}
