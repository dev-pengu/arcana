package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Backdrop;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Factory;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Slot;
import io.pengudev.arcana.client.event.RegisterRecipeDisplaysEvent;
import io.pengudev.arcana.client.gui.arcanum.ArcanumTextures;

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
 * blasting, smoking and campfire cooking) are drawn on their backdrops from the overlay texture;
 * any other type shows its ingredients in rows. Other mods register displays for their own types
 * with {@link RegisterRecipeDisplaysEvent}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeDisplays {

    private static final Map<RecipeType<?>, Factory<?>> FACTORIES = new HashMap<>();
    private static final int SLOT_STEP = 24;
    private static final int FALLBACK_PER_ROW = 4;
    private static final int FALLBACK_STEP = 20;

    static {
        FACTORIES.put(RecipeType.CRAFTING, (Factory<Recipe<?>>) (recipe, registries) -> crafting(recipe));
        Factory<Recipe<?>> cooking = (recipe, registries) -> cooking(recipe);
        FACTORIES.put(RecipeType.SMELTING, cooking);
        FACTORIES.put(RecipeType.BLASTING, cooking);
        FACTORIES.put(RecipeType.SMOKING, cooking);
        FACTORIES.put(RecipeType.CAMPFIRE_COOKING, cooking);
    }

    /** Lets other mods register their displays. Called once, during client setup. */
    public static void postRegisterEvent() {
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
