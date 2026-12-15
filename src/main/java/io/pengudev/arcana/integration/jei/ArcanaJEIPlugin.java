package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.integration.ModIntegration;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@JeiPlugin
public class ArcanaJEIPlugin implements IModPlugin {

    /**
     * Whether to skip: REI or EMI is installed, which run JEI plugins like this one too and have
     * their own.
     */
    private static boolean inactive() {
        return ModIntegration.REI.isLoaded() || ModIntegration.EMI.isLoaded();
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Constants.resource("jei_plugin");
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        if (inactive()) {
            return;
        }
        registration.register(AspectIngredient.TYPE, RecipeViewerAspects.stacks(),
                new AspectIngredient.Helper(), new AspectIngredient.Renderer());
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        if (inactive()) {
            return;
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (inactive()) {
            return;
        }
        registration.addRecipeCategories(new AspectSourceCategory(
                registration.getJeiHelpers().getGuiHelper(), AspectSource.maxRows(AspectSource.all())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (inactive()) {
            return;
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (inactive() || level == null) {
            return;
        }
        RegistryAccess access = level.registryAccess();
        registration.addRecipes(AspectSourceCategory.TYPE, AspectSource.all());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (inactive()) {
            return;
        }
    }
}
