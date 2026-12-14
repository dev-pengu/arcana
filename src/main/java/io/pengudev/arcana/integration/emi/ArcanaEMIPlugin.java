package io.pengudev.arcana.integration.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

@EmiEntrypoint
public class ArcanaEMIPlugin implements EmiPlugin {

  @Override
  public void register(EmiRegistry emiRegistry) {
    RecipeViewerAspects.stacks().forEach(stack -> emiRegistry.addEmiStack(new AspectEmiStack(stack)));
  }
}
