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
    /** Title of the arcane crafting category. */
    ARCANE_CRAFTING("Arcane Crafting"),
    /** Title of the alchemy category. */
    ALCHEMY("Alchemy"),
    /** On a recipe the player hasn't researched, above the names of the research that unlocks it. */
    REQUIRES_RESEARCH("Requires research:"),
    /** Names research the player can't see yet, on a recipe it unlocks. */
    UNKNOWN_RESEARCH("Unknown research"),
    /** Under a research's name on a recipe it unlocks: where to find it. Argument: the arcanum tab's name. */
    RESEARCH_TAB("in the %s tab"),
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
