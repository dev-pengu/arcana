package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerText;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** JEI's "Aspect Sources" category: an item, and the aspects it's made of underneath. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AspectSourceCategory implements IRecipeCategory<AspectSource> {

    public static final RecipeType<AspectSource> TYPE = RecipeType.create(
            AspectSource.CATEGORY_ID.getNamespace(), AspectSource.CATEGORY_ID.getPath(), AspectSource.class);

    private final IDrawable icon;
    private final int height;

    /**
     * @param rows rows of aspects to make room for; JEI categories have a single fixed height
     */
    public AspectSourceCategory(IGuiHelper guiHelper, int rows) {
        this.icon = guiHelper.createDrawableIngredient(AspectIngredient.TYPE, RecipeViewerAspects.categoryIcon());
        this.height = AspectSource.height(rows);
    }

    @Override
    public RecipeType<AspectSource> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ASPECT_SOURCES.text();
    }

    @Override
    public int getWidth() {
        return AspectSource.WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AspectSource recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, AspectSource.ITEM_SLOT_X + 1, AspectSource.ITEM_SLOT_Y + 1)
                .setStandardSlotBackground()
                .addItemStacks(recipe.items());

        List<AspectStack> stacks = recipe.stacks();
        for (int i = 0; i < stacks.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, recipe.aspectX(i), recipe.aspectY(i))
                    .addIngredient(AspectIngredient.TYPE, stacks.get(i));
        }
    }

    @Override
    public void draw(AspectSource recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                     double mouseY) {
        recipe.drawAmounts(graphics);
    }

    @Override
    public ResourceLocation getRegistryName(AspectSource recipe) {
        return recipe.recipeId();
    }
}
