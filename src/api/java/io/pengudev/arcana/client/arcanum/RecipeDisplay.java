package io.pengudev.arcana.client.arcanum;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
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
 * @param width    the display's width, before it is scaled
 * @param height   the display's height, before it is scaled
 * @param slots    the items, drawn over the backdrop; hovering one shows its tooltip
 * @param aspects  amounts of aspects, e.g. a recipe's vis cost, drawn over the backdrop; hovering one names it
 * @param scale    how large the whole display is drawn, e.g. 0.85 to fit a page; 1 for its own size
 * @param overlays more pictures, drawn in order over the backdrop and under the slots and aspects, e.g. an arrow
 */
public record RecipeDisplay(@Nullable Backdrop backdrop, int width, int height, List<Slot> slots,
                            List<AspectSlot> aspects, float scale, List<Backdrop> overlays) {

    public RecipeDisplay {
        slots = List.copyOf(slots);
        aspects = List.copyOf(aspects);
        overlays = List.copyOf(overlays);
        if (scale <= 0) {
            throw new IllegalArgumentException("A display's scale must be more than 0, got " + scale);
        }
    }

    /** A display with no overlays. */
    public RecipeDisplay(@Nullable Backdrop backdrop, int width, int height, List<Slot> slots,
                         List<AspectSlot> aspects, float scale) {
        this(backdrop, width, height, slots, aspects, scale, List.of());
    }

    /** A display drawn at its own size. */
    public RecipeDisplay(@Nullable Backdrop backdrop, int width, int height, List<Slot> slots,
                         List<AspectSlot> aspects) {
        this(backdrop, width, height, slots, aspects, 1);
    }

    /** A display of items only, drawn at its own size. */
    public RecipeDisplay(@Nullable Backdrop backdrop, int width, int height, List<Slot> slots) {
        this(backdrop, width, height, slots, List.of());
    }

    /** This display drawn at another scale. */
    public RecipeDisplay scaled(float scale) {
        return new RecipeDisplay(backdrop, width, height, slots, aspects, scale, overlays);
    }

    /** How wide the display is on the page, once scaled. */
    public int drawnWidth() {
        return (int) Math.ceil(width * scale);
    }

    /** How tall the display is on the page, once scaled. */
    public int drawnHeight() {
        return (int) Math.ceil(height * scale);
    }

    /**
     * A region of a texture drawn behind the slots: the backdrop, or an overlay on it.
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
     * An aspect's ink icon, as on parchment, with its amount written in ink under it. Leave
     * {@link #height()} for it, not just its size.
     *
     * @param x      the icon's left, from the display's left
     * @param y      the icon's top, from the display's top
     * @param aspect the aspect
     * @param amount how much of it
     * @param size   the icon's width and height
     */
    public record AspectSlot(int x, int y, Aspect aspect, float amount, int size) {

        /** The size of an icon drawn at its texture's own size. */
        public static final int SIZE = 16;
        /** The room the amount takes under the icon: a line of text at three quarters size. */
        public static final int AMOUNT_HEIGHT = 7;
        private static final int GAP = 4;
        private static final int TIGHT_GAP = 1;

        /** How tall the icon is with its amount under it. */
        public int height() {
            return size + AMOUNT_HEIGHT;
        }

        /** A 16 by 16 icon. */
        public AspectSlot(int x, int y, Aspect aspect, float amount) {
            this(x, y, aspect, amount, SIZE);
        }

        /** A row of 16 by 16 icons; see {@link #row(List, int, int, int)}. */
        public static List<AspectSlot> row(List<AspectStack> stacks, int width, int y) {
            return row(stacks, width, y, SIZE);
        }

        /**
         * A row of aspects centred across a width, e.g. a display's: 4 pixels apart, or 1 when that is too wide.
         *
         * @param stacks the aspects and amounts, in the order to show them
         * @param width  the width to centre the row in
         * @param y      the row's top
         * @param size   each icon's width and height
         */
        public static List<AspectSlot> row(List<AspectStack> stacks, int width, int y, int size) {
            int gap = stacks.size() * (size + GAP) - GAP <= width ? GAP : TIGHT_GAP;
            return row(stacks, width, y, size, gap);
        }

        /**
         * A row of aspects a set gap apart, centred across a width. A row wider than the width spills over both
         * sides of it equally, e.g. to leave room for long amounts.
         *
         * @param stacks the aspects and amounts, in the order to show them
         * @param width  the width to centre the row in
         * @param y      the row's top
         * @param size   each icon's width and height
         * @param gap    the space between icons
         */
        public static List<AspectSlot> row(List<AspectStack> stacks, int width, int y, int size, int gap) {
            int step = size + gap;
            int rowWidth = stacks.size() * step - (step - size);
            int left = (width - rowWidth) / 2;
            List<AspectSlot> row = new ArrayList<>();
            for (int i = 0; i < stacks.size(); i++) {
                AspectStack stack = stacks.get(i);
                row.add(new AspectSlot(left + i * step, y, stack.getAspect(), stack.getAmount(), size));
            }
            return row;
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
