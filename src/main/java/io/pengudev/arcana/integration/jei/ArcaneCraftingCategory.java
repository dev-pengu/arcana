package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerText;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import java.util.Arrays;

import javax.annotation.ParametersAreNonnullByDefault;

/** JEI's arcane crafting category, on the arcane crafting backdrop; see {@link ArcaneRecipeView}. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingCategory implements IRecipeCategory<ArcaneRecipeView> {

    public static final RecipeType<ArcaneRecipeView> TYPE = RecipeType.create(
            ArcaneRecipeView.CATEGORY_ID.getNamespace(), ArcaneRecipeView.CATEGORY_ID.getPath(),
            ArcaneRecipeView.class);

    private final IDrawable icon;

    public ArcaneCraftingCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get()));
    }

    @Override
    public RecipeType<ArcaneRecipeView> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ARCANE_CRAFTING.text();
    }

    @Override
    public int getWidth() {
        return ArcaneRecipeView.WIDTH;
    }

    @Override
    public int getHeight() {
        return ArcaneRecipeView.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArcaneRecipeView recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.grid().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, ArcaneRecipeView.gridX(i), ArcaneRecipeView.gridY(i))
                    .addItemStacks(Arrays.asList(recipe.grid().get(i).getItems()));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, ArcaneRecipeView.RESULT_X, ArcaneRecipeView.RESULT_Y)
                .addItemStack(recipe.result());
        for (int i = 0; i < recipe.vis().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, recipe.visX(i), recipe.visY(i))
                    .addIngredient(AspectIngredient.TYPE, recipe.vis().get(i));
        }
        if (recipe.shapeless()) {
            builder.setShapeless(ArcaneRecipeView.SHAPELESS_X, ArcaneRecipeView.SHAPELESS_Y);
        }
    }

    @Override
    public void draw(ArcaneRecipeView recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                     double mouseY) {
        recipe.drawBackground(graphics);
        recipe.drawAmounts(graphics);
    }

    @Override
    public ResourceLocation getRegistryName(ArcaneRecipeView recipe) {
        return recipe.id();
    }
}
