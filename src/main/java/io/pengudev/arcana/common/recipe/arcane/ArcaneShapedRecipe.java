package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneShapedRecipe extends WrappedArcaneRecipe<ShapedRecipe> {

    public ArcaneShapedRecipe(ShapedRecipe crafting, AspectList visCost, List<ResourceLocation> knowledge) {
        super(crafting, visCost, knowledge);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ArcanaRecipes.ARCANE_SHAPED.get();
    }
}
