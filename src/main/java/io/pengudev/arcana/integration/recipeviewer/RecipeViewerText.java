package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.integration.IntegrationLocalization;
import java.util.Locale;
import lombok.Getter;

/** The text of the recipe viewer integrations, the same for JEI, REI and EMI. */
public enum RecipeViewerText implements IntegrationLocalization {
  /** Tooltip line marking a recipe viewer entry as an aspect. */
  ASPECT("Aspect"),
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
