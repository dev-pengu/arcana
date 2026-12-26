package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;

import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/** EMI's alchemy recipe, on the crucible backdrop; see {@link AlchemyRecipeView}. */
public class AlchemyEmiRecipe implements EmiRecipe {

    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(AlchemyRecipeView.CATEGORY_ID,
            EmiStack.of(ArcanaBlocks.CRUCIBLE.get()));

    private final AlchemyRecipeView view;
    private final EmiIngredient catalyst;
    private final List<EmiStack> aspects;
    private final EmiStack result;

    public AlchemyEmiRecipe(AlchemyRecipeView view) {
        this.view = view;
        this.catalyst = EmiIngredient.of(view.catalyst());
        this.aspects = view.aspects().stream()
                .<EmiStack>map(stack -> new AspectEmiStack(stack).setAmount(Math.max(1, (long) stack.getAmount())))
                .toList();
        this.result = EmiStack.of(view.result());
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
        return view.locked() ? List.of() : List.of(catalyst);
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.copyOf(aspects);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(result);
    }

    @Override
    public int getDisplayWidth() {
        return AlchemyRecipeView.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return AlchemyRecipeView.HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(0, 0, AlchemyRecipeView.WIDTH, AlchemyRecipeView.HEIGHT,
                (graphics, mouseX, mouseY, delta) -> view.drawBackground(graphics));
        if (!view.locked()) {
            widgets.addSlot(catalyst, AlchemyRecipeView.CATALYST_X - 1, AlchemyRecipeView.CATALYST_Y - 1)
                    .drawBack(false);
        }
        widgets.addSlot(result, AlchemyRecipeView.RESULT_X - 1, AlchemyRecipeView.RESULT_Y - 1)
                .drawBack(false)
                .recipeContext(this);
        for (int i = 0; i < aspects.size(); i++) {
            widgets.addSlot(aspects.get(i), view.aspectX(i) - 1, view.aspectY(i) - 1).drawBack(false);
            widgets.addText(view.amountText(i), view.amountX(i), view.amountY(i), AlchemyRecipeView.AMOUNT_COLOR,
                    true);
        }
    }
}
