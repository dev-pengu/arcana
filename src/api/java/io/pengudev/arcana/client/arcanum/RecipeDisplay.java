package io.pengudev.arcana.client.arcanum;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * How a recipe is drawn on a recipe page in the arcanum: a backdrop from a texture, with items
 * placed on it. The page draws the recipe's result and title above the display, so a display only
 * needs the inputs. Coordinates are from the display's top left, and the display is centred across
 * the page, which is 105 pixels wide.
 *
 * <p>
 * Displays are made by a {@link Factory}, registered for a recipe type with
 * {@link io.pengudev.arcana.client.event.RegisterRecipeDisplaysEvent}. A recipe type with no
 * display shows its ingredients in rows.
 *
 * @param backdrop the picture behind the slots, or null for none
 * @param width    the display's width
 * @param height   the display's height
 * @param slots    the items, drawn over the backdrop; hovering one shows its tooltip
 */
public record RecipeDisplay(@Nullable Backdrop backdrop, int width, int height, List<Slot> slots) {

    public RecipeDisplay {
        slots = List.copyOf(slots);
    }

    /**
     * A region of a texture drawn behind the slots.
     *
     * @param texture the texture, e.g. {@code mymod:textures/gui/arcanum_recipes.png}; it is read as
     *                256 by 256
     * @param x       where to draw it, from the display's left
     * @param y       where to draw it, from the display's top
     * @param u       the region's left in the texture
     * @param v       the region's top in the texture
     * @param width   the region's width
     * @param height  the region's height
     */
    public record Backdrop(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {}

    /**
     * A 16 by 16 item slot. A slot with several stacks shows each in turn, changing every 1.5
     * seconds, e.g. every item an ingredient accepts. A slot with none is left empty.
     *
     * @param x      the slot's left, from the display's left
     * @param y      the slot's top, from the display's top
     * @param stacks the stacks to show
     */
    public record Slot(int x, int y, List<ItemStack> stacks) {

        public Slot {
            stacks = List.copyOf(stacks);
        }

        /** A slot showing every item an ingredient accepts. */
        public static Slot of(int x, int y, Ingredient ingredient) {
            return new Slot(x, y, Arrays.asList(ingredient.getItems()));
        }

        /** A slot showing one stack, or nothing if it is empty. */
        public static Slot of(int x, int y, ItemStack stack) {
            return new Slot(x, y, stack.isEmpty() ? List.of() : List.of(stack));
        }
    }

    /**
     * Makes the displays for recipes of one type.
     *
     * @param <T> the recipe type's recipe class
     */
    @FunctionalInterface
    public interface Factory<T extends Recipe<?>> {

        /**
         * Returns how to draw a recipe.
         *
         * @param recipe     the recipe
         * @param registries the client level's registries, e.g. for
         *                   {@link Recipe#getResultItem(RegistryAccess)}
         * @return the recipe's display, or null to show its ingredients in rows instead
         */
        @Nullable
        RecipeDisplay display(T recipe, RegistryAccess registries);
    }
}
