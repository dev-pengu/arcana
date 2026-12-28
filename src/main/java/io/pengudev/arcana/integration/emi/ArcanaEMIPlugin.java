package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.gui.alchemy.AlembicScreen;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.FilteredLabelDisplays;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerKnowledge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.registry.EmiStackList;
import dev.emi.emi.runtime.EmiReloadManager;
import dev.emi.emi.search.EmiSearch;

import java.util.List;

/**
 * Arcana's EMI plugin. Undiscovered aspects, and crystals until aspect crystallization is learned, are kept out of
 * EMI's list by
 * {@link io.pengudev.arcana.mixins.compat.emi.EmiStackListMixin}, which this refreshes when
 * discoveries change. Arcane and alchemy recipes are added in full once researched, and until then locked, showing only
 * the result and the research that unlocks them; it reloads when the player's knowledge changes.
 */
@EmiEntrypoint
public class ArcanaEMIPlugin implements EmiPlugin {

    private static boolean refresherAdded;

    /**
     * Whether EMI should list the stack: anything but an aspect the player hasn't discovered, or a crystal before
     * aspect crystallization is learned.
     */
    public static boolean isListed(EmiStack stack) {
        if (stack instanceof AspectEmiStack aspect) {
            return RecipeViewerAspects.isShown(aspect.getAspect());
        }
        return !RecipeViewerKnowledge.isHidden(stack.getItemStack());
    }

    private static void refreshList() {
        if (EmiReloadManager.isLoaded()) {
            EmiStackList.bakeFiltered();
            EmiSearch.update();
        }
    }

    @Override
    public void register(EmiRegistry emiRegistry) {
        if (!refresherAdded) {
            refresherAdded = true;
            RecipeViewerAspects.onDiscoveriesChanged(ArcanaEMIPlugin::refreshList);
            RecipeViewerKnowledge.onKnowledgeChanged(ArcanaEMIPlugin::refreshList);
            RecipeViewerKnowledge.onKnowledgeChanged(EmiReloadBatcher::request);
        }
        RecipeViewerAspects.stacks().forEach(stack -> emiRegistry.addEmiStack(new AspectEmiStack(stack)));
        emiRegistry.setDefaultComparison(ArcanaItems.ASPECT_CRYSTAL.get(), Comparison.compareNbt());
        emiRegistry.setDefaultComparison(ArcanaItems.ESSENCE.get(), Comparison.compareNbt());
        emiRegistry.setDefaultComparison(ArcanaItems.JAR_LABEL.get(), Comparison.compareNbt());
        emiRegistry.setDefaultComparison(ArcanaItems.PHIAL.get(), Comparison
                .of((a, b) -> PhialItem.getAspect(a.getItemStack()) == PhialItem.getAspect(b.getItemStack())));
        // Dragging an aspect onto an empty, unlocked alembic's tank locks it to that aspect
        emiRegistry.addDragDropHandler(AlembicScreen.class, new EmiDragDropHandler.BoundsBased<>((screen, add) -> {
            Rect2i area = screen.aspectDropArea();
            if (area != null) {
                add.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()),
                        ingredient -> ingredient.getEmiStacks().stream()
                                .filter(AspectEmiStack.class::isInstance)
                                .findFirst()
                                .ifPresent(stack -> screen.dropAspect(((AspectEmiStack) stack).getAspect())));
            }
        }));

        emiRegistry.addCategory(AspectSourceEmiRecipe.CATEGORY);
        AspectSource.all().stream()
                .filter(AspectSource::isShown)
                .forEach(source -> emiRegistry.addRecipe(new AspectSourceEmiRecipe(source)));

        for (ShapelessRecipe recipe : FilteredLabelDisplays.recipes()) {
            ItemStack phial = recipe.getIngredients().get(1).getItems()[0];
      emiRegistry.addRecipe(
          new EmiCraftingRecipe(
              List.of(
                  EmiIngredient.of(recipe.getIngredients().get(0)),
                  EmiStack.of(phial).setRemainder(EmiStack.of(phial))),
              EmiStack.of(recipe.getResultItem(RegistryAccess.EMPTY)),
              Constants.resource(recipe.getId().getNamespace(), "/" + recipe.getId().getPath())));
        }

        EmiStack table = EmiStack.of(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        emiRegistry.addCategory(ArcaneCraftingEmiRecipe.CATEGORY);
        emiRegistry.addWorkstation(ArcaneCraftingEmiRecipe.CATEGORY, table);
        emiRegistry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, table);
        emiRegistry.addRecipeHandler(ArcanaMenus.ARCANE_CRAFTING_TABLE.get(), new ArcaneCraftingRecipeHandler());
        emiRegistry.addCategory(AlchemyEmiRecipe.CATEGORY);
        emiRegistry.addWorkstation(AlchemyEmiRecipe.CATEGORY, EmiStack.of(ArcanaBlocks.CRUCIBLE.get()));
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            ArcaneRecipeView.all(level.getRecipeManager(), level.registryAccess()).stream()
                    .filter(ArcaneRecipeView::isShown)
                    .forEach(view -> emiRegistry.addRecipe(new ArcaneCraftingEmiRecipe(view)));
            AlchemyRecipeView.all(level.getRecipeManager(), level.registryAccess()).stream()
                    .filter(AlchemyRecipeView::isShown)
                    .forEach(view -> emiRegistry.addRecipe(new AlchemyEmiRecipe(view)));
        }
    }
}
