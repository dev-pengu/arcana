package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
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

/** JEI's alchemy category, on the crucible backdrop; see {@link AlchemyRecipeView}. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlchemyCategory implements IRecipeCategory<AlchemyRecipeView> {

    public static final RecipeType<AlchemyRecipeView> TYPE = RecipeType.create(
            AlchemyRecipeView.CATEGORY_ID.getNamespace(), AlchemyRecipeView.CATEGORY_ID.getPath(),
            AlchemyRecipeView.class);

    private final IDrawable icon;

    public AlchemyCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(ArcanaBlocks.CRUCIBLE.get()));
    }

    @Override
    public RecipeType<AlchemyRecipeView> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ALCHEMY.text();
    }

    @Override
    public int getWidth() {
        return AlchemyRecipeView.WIDTH;
    }

    @Override
    public int getHeight() {
        return AlchemyRecipeView.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlchemyRecipeView recipe, IFocusGroup focuses) {
        if (!recipe.locked()) {
            builder.addSlot(RecipeIngredientRole.INPUT, AlchemyRecipeView.CATALYST_X, AlchemyRecipeView.CATALYST_Y)
                    .addItemStacks(Arrays.asList(recipe.catalyst().getItems()));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, AlchemyRecipeView.RESULT_X, AlchemyRecipeView.RESULT_Y)
                .addItemStack(recipe.result());
        for (int i = 0; i < recipe.aspects().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, recipe.aspectX(i), recipe.aspectY(i))
                    .addIngredient(AspectIngredient.TYPE, recipe.aspects().get(i));
        }
    }

    @Override
    public void draw(AlchemyRecipeView recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                     double mouseY) {
        recipe.drawBackground(graphics);
        recipe.drawAmounts(graphics);
    }

    @Override
    public ResourceLocation getRegistryName(AlchemyRecipeView recipe) {
        return recipe.id();
    }
}
