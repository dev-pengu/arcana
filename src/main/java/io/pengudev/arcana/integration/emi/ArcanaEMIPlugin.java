package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public class ArcanaEMIPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry emiRegistry) {
        RecipeViewerAspects.stacks().forEach(stack -> emiRegistry.addEmiStack(new AspectEmiStack(stack)));

        emiRegistry.addCategory(AspectSourceEmiRecipe.CATEGORY);
        AspectSource.all().forEach(source -> emiRegistry.addRecipe(new AspectSourceEmiRecipe(source)));
    }
}
