package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;

import java.util.Locale;

/** The text of the recipe viewer integrations, the same for JEI, REI and EMI. */
public enum RecipeViewerText implements LocalizationText {

    /** Tooltip line marking a recipe viewer entry as an aspect. */
    ASPECT("Aspect"),
    /** Title of the category listing which items have which aspects. */
    ASPECT_SOURCES("Aspect Sources"),
    ;

    @Getter
    private final String englishText;

    RecipeViewerText(String englishText) {
        this.englishText = englishText;
    }

    @Override
    public String getTranslationKey() {
        return "arcana.recipe_viewer." + name().toLowerCase(Locale.ROOT);
    }
}
