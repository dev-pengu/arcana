package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.integration.recipeviewer.AspectSource;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;

import java.util.List;
import java.util.Optional;

/** REI's "Aspect Sources" recipe: the item as the input, and one output per aspect. */
public class AspectSourceDisplay extends BasicDisplay {

    public static final CategoryIdentifier<AspectSourceDisplay> CATEGORY = CategoryIdentifier
            .of(AspectSource.CATEGORY_ID);

    private final AspectSource source;

    public AspectSourceDisplay(AspectSource source) {
        super(
                List.of(EntryIngredients.ofItemStacks(source.items())),
                source.stacks().stream()
                        .map(stack -> EntryIngredients.of(AspectEntryDefinition.TYPE, List.of(stack)))
                        .toList(),
                Optional.of(source.recipeId()));
        this.source = source;
    }

    /** Returns the item and aspects this display shows. */
    public AspectSource source() {
        return source;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }
}
