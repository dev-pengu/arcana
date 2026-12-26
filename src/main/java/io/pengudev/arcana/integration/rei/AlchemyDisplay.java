package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** An alchemy recipe in REI: the catalyst first, when shown, then the aspects. */
public class AlchemyDisplay extends BasicDisplay {

    public static final CategoryIdentifier<AlchemyDisplay> CATEGORY = CategoryIdentifier
            .of(AlchemyRecipeView.CATEGORY_ID);

    private final AlchemyRecipeView view;

    public AlchemyDisplay(AlchemyRecipeView view) {
        super(inputs(view), List.of(EntryIngredients.of(view.result())), Optional.of(view.id()));
        this.view = view;
    }

    private static List<EntryIngredient> inputs(AlchemyRecipeView view) {
        List<EntryIngredient> inputs = new ArrayList<>();
        if (!view.locked()) {
            inputs.add(EntryIngredients.ofIngredient(view.catalyst()));
        }
        view.aspects().forEach(stack -> inputs.add(EntryIngredients.of(AspectEntryDefinition.TYPE, List.of(stack))));
        return inputs;
    }

    public AlchemyRecipeView view() {
        return view;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }
}
