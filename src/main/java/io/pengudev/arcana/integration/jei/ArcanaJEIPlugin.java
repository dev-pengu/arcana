package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.gui.alchemy.AlembicScreen;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.integration.ModIntegration;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.FilteredLabelDisplays;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerKnowledge;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@JeiPlugin
public class ArcanaJEIPlugin implements IModPlugin {

    private static @Nullable IIngredientManager ingredients;
    private static @Nullable IRecipeManager recipes;
    private static List<ArcaneRecipeView> arcane = List.of();
    private static List<AlchemyRecipeView> alchemy = List.of();
    private static List<AspectSource> sources = List.of();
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
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ArcanaItems.ASPECT_CRYSTAL.get(),
                byAspect(CrystalItem::getAspect));
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ArcanaItems.ESSENCE.get(),
                byAspect(EssenceItem::getAspect));
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ArcanaItems.PHIAL.get(),
                byAspect(PhialItem::getAspect));
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ArcanaItems.JAR_LABEL.get(),
                byAspect(JarLabelItem::getAspect));
    }

    private static IIngredientSubtypeInterpreter<ItemStack> byAspect(Function<ItemStack, @Nullable Aspect> aspectOf) {
        return (stack, context) -> {
            Aspect aspect = aspectOf.apply(stack);
            ResourceLocation id = aspect == null ? null : aspect.id();
            return id == null ? IIngredientSubtypeInterpreter.NONE : id.toString();
        };
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (inactive()) {
            return;
        }
        registration.addRecipeCategories(new AspectSourceCategory(
                registration.getJeiHelpers().getGuiHelper(), AspectSource.maxRows(AspectSource.all())),
                new ArcaneCraftingCategory(registration.getJeiHelpers().getGuiHelper()),
                new AlchemyCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        if (inactive()) {
            return;
        }
        registration.addRecipeTransferHandler(new ArcaneCraftingTransferHandler(registration.getTransferHelper()),
                ArcaneCraftingCategory.TYPE);
        registration.addRecipeTransferHandler(ArcaneCraftingTableMenu.class, ArcanaMenus.ARCANE_CRAFTING_TABLE.get(),
                RecipeTypes.CRAFTING, ArcaneCraftingTableMenu.GRID_START,
                ArcaneCraftingTableMenu.GRID_END - ArcaneCraftingTableMenu.GRID_START,
                ArcaneCraftingTableMenu.INVENTORY_START,
                ArcaneCraftingTableMenu.HOTBAR_END - ArcaneCraftingTableMenu.INVENTORY_START);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(AlembicScreen.class, new AlembicFilterHandler());
    }

    /** Dragging an aspect onto an empty, unlocked alembic's tank locks it to that aspect. */
    private static final class AlembicFilterHandler implements IGhostIngredientHandler<AlembicScreen> {

        @Override
        public <I> List<Target<I>> getTargetsTyped(AlembicScreen screen, ITypedIngredient<I> ingredient,
                                                   boolean doStart) {
            Rect2i area = screen.aspectDropArea();
            if (area == null || ingredient.getIngredient(AspectIngredient.TYPE).isEmpty()) {
                return List.of();
            }
            return List.of(new Target<>() {

                @Override
                public Rect2i getArea() {
                    return area;
                }

                @Override
                public void accept(I dropped) {
                    if (dropped instanceof AspectStack stack) {
                        screen.dropAspect(stack.getAspect());
                    }
                }
            });
        }

        @Override
        public void onComplete() {}
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (inactive()) {
            return;
        }
        ItemStack table = new ItemStack(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        registration.addRecipeCatalyst(table, ArcaneCraftingCategory.TYPE, RecipeTypes.CRAFTING);
        registration.addRecipeCatalyst(new ItemStack(ArcanaBlocks.CRUCIBLE.get()), AlchemyCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (inactive() || level == null) {
            return;
        }
        RegistryAccess access = level.registryAccess();
        sources = AspectSource.all();
        registration.addRecipes(AspectSourceCategory.TYPE, sources);
        arcane = ArcaneRecipeView.all(level.getRecipeManager(), access);
        registration.addRecipes(ArcaneCraftingCategory.TYPE, arcane);
        alchemy = AlchemyRecipeView.all(level.getRecipeManager(), access);
        registration.addRecipes(AlchemyCategory.TYPE, alchemy);
        registration.addRecipes(RecipeTypes.CRAFTING, new ArrayList<>(FilteredLabelDisplays.recipes()));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (inactive()) {
            return;
        }
        ingredients = jeiRuntime.getIngredientManager();
        recipes = jeiRuntime.getRecipeManager();
        if (!refresherAdded) {
            refresherAdded = true;
            RecipeViewerAspects.onDiscoveriesChanged(ArcanaJEIPlugin::refreshAspects);
            RecipeViewerKnowledge.onKnowledgeChanged(ArcanaJEIPlugin::refreshRecipes);
            RecipeViewerKnowledge.onKnowledgeChanged(ArcanaJEIPlugin::refreshCrystals);
        }
        refreshAspects();
        refreshRecipes();
        refreshCrystals();
    }

    @Override
    public void onRuntimeUnavailable() {
        ingredients = null;
        recipes = null;
    }

    private static void refreshRecipes() {
        IRecipeManager manager = recipes;
        if (manager == null) {
            return;
        }
        List<ArcaneRecipeView> hide = new ArrayList<>();
        List<ArcaneRecipeView> show = new ArrayList<>();
        for (ArcaneRecipeView view : arcane) {
            (view.isShown() ? show : hide).add(view);
        }
        if (!hide.isEmpty()) {
            manager.hideRecipes(ArcaneCraftingCategory.TYPE, hide);
        }
        if (!show.isEmpty()) {
            manager.unhideRecipes(ArcaneCraftingCategory.TYPE, show);
        }
        List<AlchemyRecipeView> hideAlchemy = new ArrayList<>();
        List<AlchemyRecipeView> showAlchemy = new ArrayList<>();
        for (AlchemyRecipeView view : alchemy) {
            (view.isShown() ? showAlchemy : hideAlchemy).add(view);
        }
        if (!hideAlchemy.isEmpty()) {
            manager.hideRecipes(AlchemyCategory.TYPE, hideAlchemy);
        }
        if (!showAlchemy.isEmpty()) {
            manager.unhideRecipes(AlchemyCategory.TYPE, showAlchemy);
        }
        List<AspectSource> hideSources = new ArrayList<>();
        List<AspectSource> showSources = new ArrayList<>();
        for (AspectSource source : sources) {
            (source.isShown() ? showSources : hideSources).add(source);
        }
        if (!hideSources.isEmpty()) {
            manager.hideRecipes(AspectSourceCategory.TYPE, hideSources);
        }
        if (!showSources.isEmpty()) {
            manager.unhideRecipes(AspectSourceCategory.TYPE, showSources);
        }
    }

    /** Takes crystals out of JEI's list until aspect crystallization is learned, and puts them back after. */
    private static void refreshCrystals() {
        IIngredientManager manager = ingredients;
        if (manager == null) {
            return;
        }
        List<ItemStack> listed = manager.getAllItemStacks().stream()
                .filter(stack -> stack.is(ArcanaItems.ASPECT_CRYSTAL.get()))
                .toList();
        if (!RecipeViewerKnowledge.knowsCrystallization()) {
            if (!listed.isEmpty()) {
                manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, listed);
            }
        } else if (listed.isEmpty()) {
            manager.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, RecipeViewerKnowledge.crystals());
        }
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
