package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneShapelessRecipe extends WrappedArcaneRecipe<ShapelessRecipe> {

    public ArcaneShapelessRecipe(ShapelessRecipe crafting, AspectList visCost, List<ResourceLocation> knowledge) {
        super(crafting, visCost, knowledge);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ArcanaRecipes.ARCANE_SHAPELESS.get();
    }
}
