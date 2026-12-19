package io.pengudev.arcana.research.arcanum;

import org.jetbrains.annotations.Nullable;

/**
 * A page that shows a recipe, of any recipe type, with an optional title and text. Its type is
 * {@code arcana:recipe}.
 */
public interface RecipeEntryPage extends EntryPage {

    /** Returns the title shown above the recipe, or {@code null} if it has none. */
    @Nullable
    ArcanumText title();

    /**
     * Returns the id of the recipe to show, e.g. {@code "arcana:arcane_workbench"}. The recipe isn't
     * checked when the page loads, so it may not exist.
     */
    String recipeId();

    /** Returns the text shown with the recipe, or {@code null} if it has none. */
    @Nullable
    ArcanumText text();
}
