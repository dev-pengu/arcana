package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;

import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/** EMI's arcane crafting recipe, on the arcane crafting backdrop; see {@link ArcaneRecipeView}. */
public class ArcaneCraftingEmiRecipe implements EmiRecipe {

    /** The category, named by the {@code emi.category.arcana.arcane_crafting} translation. */
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(ArcaneRecipeView.CATEGORY_ID,
            EmiStack.of(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get()));

    private final ArcaneRecipeView view;
    private final List<EmiIngredient> grid;
    private final List<EmiStack> vis;
    private final EmiStack result;

    public ArcaneCraftingEmiRecipe(ArcaneRecipeView view) {
        this.view = view;
        this.grid = view.grid().stream().map(EmiIngredient::of).toList();
        this.vis = view.vis().stream()
                .<EmiStack>map(stack -> new AspectEmiStack(stack).setAmount(Math.max(1, (long) stack.getAmount())))
                .toList();
        this.result = EmiStack.of(view.result());
    }

    /** Returns the recipe this shows. */
    public ArcaneRecipeView view() {
        return view;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return view.id();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return grid;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.copyOf(vis);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(result);
    }

    @Override
    public int getDisplayWidth() {
        return ArcaneRecipeView.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return ArcaneRecipeView.HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(0, 0, ArcaneRecipeView.WIDTH, ArcaneRecipeView.HEIGHT,
                (graphics, mouseX, mouseY, delta) -> view.drawBackground(graphics));
        for (int i = 0; i < grid.size(); i++) {
            widgets.addSlot(grid.get(i), ArcaneRecipeView.gridX(i) - 1, ArcaneRecipeView.gridY(i) - 1)
                    .drawBack(false);
        }
        widgets.addSlot(result, ArcaneRecipeView.RESULT_X - 1, ArcaneRecipeView.RESULT_Y - 1)
                .drawBack(false)
                .recipeContext(this);
        if (view.shapeless()) {
            widgets.addTexture(EmiTexture.SHAPELESS, ArcaneRecipeView.SHAPELESS_X, ArcaneRecipeView.SHAPELESS_Y);
        }
        for (int i = 0; i < vis.size(); i++) {
            widgets.addSlot(vis.get(i), view.visX(i) - 1, view.visY(i) - 1).drawBack(false);
            widgets.addText(view.amountText(i), view.amountX(i), view.amountY(i), ArcaneRecipeView.AMOUNT_COLOR,
                    true);
        }
    }
}
