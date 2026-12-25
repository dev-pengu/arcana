package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.InputIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ArcaneCraftingDisplay extends BasicDisplay {

    public static final CategoryIdentifier<ArcaneCraftingDisplay> CATEGORY = CategoryIdentifier
            .of(ArcaneRecipeView.CATEGORY_ID);

    private final ArcaneRecipeView view;

    public ArcaneCraftingDisplay(ArcaneRecipeView view) {
        super(inputs(view), List.of(EntryIngredients.of(view.result())), Optional.of(view.id()));
        this.view = view;
    }

    private static List<EntryIngredient> inputs(ArcaneRecipeView view) {
        List<EntryIngredient> inputs = new ArrayList<>();
        view.grid().forEach(ingredient -> inputs.add(EntryIngredients.ofIngredient(ingredient)));
        view.vis().forEach(stack -> inputs.add(EntryIngredients.of(AspectEntryDefinition.TYPE, List.of(stack))));
        return inputs;
    }

    public ArcaneRecipeView view() {
        return view;
    }

    @Override
    public List<InputIngredient<EntryStack<?>>> getInputIngredients(@Nullable AbstractContainerMenu menu,
                                                                    @Nullable Player player) {
        List<InputIngredient<EntryStack<?>>> grid = new ArrayList<>();
        for (int i = 0; i < view.grid().size(); i++) {
            grid.add(InputIngredient.of(i, getInputEntries().get(i)));
        }
        return grid;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }
}
