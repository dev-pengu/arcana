package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/** EMI's "Aspect Sources" recipe: an item, and the aspects it's made of underneath. */
public class AspectSourceEmiRecipe implements EmiRecipe {

    /** The category, named by the {@code emi.category.arcana.aspect_sources} translation. */
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(AspectSource.CATEGORY_ID,
            new AspectEmiStack(RecipeViewerAspects.categoryIcon()));

    private final AspectSource source;
    private final EmiIngredient item;
    private final List<EmiStack> aspects;

    public AspectSourceEmiRecipe(AspectSource source) {
        this.source = source;
        // A list ingredient cycles through its items
        this.item = EmiIngredient.of(source.items().stream().map(EmiStack::of).toList());
        this.aspects = source.stacks().stream()
                .map(stack -> new AspectEmiStack(stack).setAmount(Math.max(1, (long) stack.getAmount())))
                .toList();
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    /** EMI expects ids it didn't load from data to start with a slash. */
    @Override
    public ResourceLocation getId() {
        return Constants.resource("/" + source.recipeId().getPath());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of(item);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return aspects;
    }

    @Override
    public int getDisplayWidth() {
        return AspectSource.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return AspectSource.height(source.rows());
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(item, AspectSource.ITEM_SLOT_X, AspectSource.ITEM_SLOT_Y);

        // EMI slots take the position of their 18x18 area and draw the stack 1px in
        for (int i = 0; i < aspects.size(); i++) {
            widgets.addSlot(aspects.get(i), source.aspectX(i) - 1, source.aspectY(i) - 1)
                    .drawBack(false)
                    .recipeContext(this);
            widgets.addText(source.amountText(i), source.amountX(i), source.amountY(i),
                    AspectSource.TEXT_COLOR, false);
        }
    }
}
