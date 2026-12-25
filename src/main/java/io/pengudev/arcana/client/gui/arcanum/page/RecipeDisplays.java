package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.AspectSlot;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Backdrop;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Factory;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Slot;
import io.pengudev.arcana.client.event.RegisterRecipeDisplaysEvent;
import io.pengudev.arcana.client.gui.arcanum.ArcanumTextures;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.ModLoader;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How each recipe type is drawn on a recipe page. Crafting and the cooking types (smelting,
 * blasting, smoking and campfire cooking) and arcane crafting are drawn on their backdrops from the overlay texture;
 * any other type shows its ingredients in rows. Other mods register displays for their own types
 * with {@link RegisterRecipeDisplaysEvent}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeDisplays {

    private static final Map<RecipeType<?>, Factory<?>> FACTORIES = new HashMap<>();
    private static final int SLOT_STEP = 24;
    private static final int FALLBACK_PER_ROW = 4;
    private static final int FALLBACK_STEP = 20;
    private static final int ARCANE_SIZE = 84;
    private static final int ARCANE_GRID_INSET = 10;
    private static final int ASPECT_GAP = 2;
    private static final int ARCANE_ASPECT_SIZE = 12;
    private static final int ARCANE_ASPECT_SPACING = 6;
    private static final float ARCANE_SCALE = 0.85F;

    static {
        FACTORIES.put(RecipeType.CRAFTING, (Factory<Recipe<?>>) (recipe, registries) -> crafting(recipe));
        Factory<Recipe<?>> cooking = (recipe, registries) -> cooking(recipe);
        FACTORIES.put(RecipeType.SMELTING, cooking);
        FACTORIES.put(RecipeType.BLASTING, cooking);
        FACTORIES.put(RecipeType.SMOKING, cooking);
        FACTORIES.put(RecipeType.CAMPFIRE_COOKING, cooking);
    }

    /** Registers Arcana's own displays, then lets other mods register theirs. Called once, during client setup. */
    public static void postRegisterEvent() {
        FACTORIES.put(ArcanaRecipes.ARCANE_CRAFTING.get(),
                (Factory<ArcaneRecipe>) (recipe, registries) -> arcane(recipe));
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterRecipeDisplaysEvent(FACTORIES::put));
    }

    /** The recipe's display: its type's, or the plain one if its type has none. */
    public static RecipeDisplay display(Recipe<?> recipe, RegistryAccess registries) {
        RecipeDisplay display = null;
        try {
            display = displayFor(recipe, registries);
        } catch (ClassCastException e) {
            ArcanaMod.log().warn("Recipe {} isn't the class its type {} expects; showing its ingredients instead",
                    recipe.getId(), recipe.getType(), e);
        }
        return display != null ? display : fallback(recipe);
    }

    /** Every recipe of a type is the type's class, so its factory can take it. */
    @SuppressWarnings("unchecked")
    private static <T extends Recipe<?>> @Nullable RecipeDisplay displayFor(T recipe, RegistryAccess registries) {
        Factory<T> factory = (Factory<T>) FACTORIES.get(recipe.getType());
        return factory == null ? null : factory.display(recipe, registries);
    }

    /** A 3x3 grid; shaped recipes fill it from the top left, as in a crafting table. */
    private static RecipeDisplay crafting(Recipe<?> recipe) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        int columns = recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < ingredients.size() && i < 9; i++) {
            slots.add(Slot.of(4 + i % columns * SLOT_STEP, 4 + i / columns * SLOT_STEP, ingredients.get(i)));
        }
        return new RecipeDisplay(new Backdrop(ArcanumTextures.BACKDROPS, 0, 0, 145, 1, 72, 72), 72, 72, slots);
    }

    /**
     * The 3x3 grid on the arcane rune circle, as in a crafting table, with the vis it costs in a row of ink icons
     * with their amounts under it, in the arcane crafting table's order; drawn a little small to leave room for the
     * page's title.
     */
    public static RecipeDisplay arcane(ArcaneRecipe recipe) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        int columns = recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < ingredients.size() && i < 9; i++) {
            slots.add(Slot.of(ARCANE_GRID_INSET + i % columns * SLOT_STEP,
                    ARCANE_GRID_INSET + i / columns * SLOT_STEP, ingredients.get(i)));
        }
        List<AspectStack> vis = ArcaneCrafting.PRIMALS.get().stream()
                .filter(primal -> recipe.visCost().get(primal) > 0)
                .map(primal -> new AspectStack(primal, recipe.visCost().get(primal)))
                .toList();
        int height = vis.isEmpty() ? ARCANE_SIZE :
                ARCANE_SIZE + ASPECT_GAP + ARCANE_ASPECT_SIZE + AspectSlot.AMOUNT_HEIGHT;
        return new RecipeDisplay(new Backdrop(ArcanumTextures.BACKDROPS, 0, 0, 73, 75, ARCANE_SIZE, ARCANE_SIZE),
                ARCANE_SIZE, height, slots,
                AspectSlot.row(vis, ARCANE_SIZE, ARCANE_SIZE + ASPECT_GAP, ARCANE_ASPECT_SIZE, ARCANE_ASPECT_SPACING),
                ARCANE_SCALE);
    }

    /** The input in the furnace's frame, over the flames. */
    private static @Nullable RecipeDisplay cooking(Recipe<?> recipe) {
        if (!(recipe instanceof AbstractCookingRecipe) || recipe.getIngredients().isEmpty()) {
            return null;
        }
        return new RecipeDisplay(new Backdrop(ArcanumTextures.BACKDROPS, 0, 0, 219, 1, 34, 48), 34, 48,
                List.of(Slot.of(9, 9, recipe.getIngredients().get(0))));
    }

    /** The ingredients in rows, with no backdrop. */
    private static RecipeDisplay fallback(Recipe<?> recipe) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        List<Slot> slots = new ArrayList<>();
        for (Ingredient ingredient : ingredients) {
            if (!ingredient.isEmpty()) {
                int i = slots.size();
                slots.add(Slot.of(i % FALLBACK_PER_ROW * FALLBACK_STEP, i / FALLBACK_PER_ROW * FALLBACK_STEP,
                        ingredient));
            }
        }
        int columns = Math.min(slots.size(), FALLBACK_PER_ROW);
        int rows = (slots.size() + FALLBACK_PER_ROW - 1) / FALLBACK_PER_ROW;
        return new RecipeDisplay(null, Math.max(0, columns * FALLBACK_STEP - 4), Math.max(0, rows * FALLBACK_STEP - 4),
                slots);
    }
}
