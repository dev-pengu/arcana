package io.pengudev.arcana.api.recipe;

import io.pengudev.arcana.api.essence.Essence;
import io.pengudev.arcana.api.essence.EssenceList;
import io.pengudev.arcana.api.research.Researchable;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

public interface ArcaneRecipe extends Researchable, Recipe<ArcaneCraftingContainer> {

    ItemStack getRecipeOutput();

    EssenceList getEssences();

    EssenceList getEssences(ArcaneCraftingContainer container);
}
