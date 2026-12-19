package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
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
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@JeiPlugin
public class ArcanaJEIPlugin implements IModPlugin {

    private static @Nullable IIngredientManager ingredients;
    private static boolean refresherAdded;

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
        ingredients = jeiRuntime.getIngredientManager();
        if (!refresherAdded) {
            refresherAdded = true;
            RecipeViewerAspects.onDiscoveriesChanged(ArcanaJEIPlugin::refreshAspects);
        }
        refreshAspects();
    }

    @Override
    public void onRuntimeUnavailable() {
        ingredients = null;
    }

    /** Takes undiscovered aspects out of JEI's list, and puts newly discovered ones in. */
    private static void refreshAspects() {
        IIngredientManager manager = ingredients;
        if (manager == null) {
            return;
        }
        Set<Aspect> listed = new HashSet<>();
        List<AspectStack> hide = new ArrayList<>();
        for (AspectStack stack : manager.getAllIngredients(AspectIngredient.TYPE)) {
            listed.add(stack.getAspect());
            if (!RecipeViewerAspects.isShown(stack.getAspect())) {
                hide.add(stack);
            }
        }
        List<AspectStack> show = RecipeViewerAspects.stacks().stream()
                .filter(stack -> RecipeViewerAspects.isShown(stack.getAspect()) && !listed.contains(stack.getAspect()))
                .toList();
        if (!hide.isEmpty()) {
            manager.removeIngredientsAtRuntime(AspectIngredient.TYPE, hide);
        }
        if (!show.isEmpty()) {
            manager.addIngredientsAtRuntime(AspectIngredient.TYPE, show);
        }
    }
}
