package io.pengudev.arcana.client.arcanum;

import io.pengudev.arcana.research.arcanum.ArcanumText;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A building block of an arcanum page. A {@link PageLayout} turns an entry page into a list of
 * elements; the arcanum then lays them out down the page, top to bottom, and draws them in its own
 * style. When the elements don't fit on one page they carry on over as many as they need.
 *
 * <p>
 * {@link Text} and {@link Bullets} split between lines when they reach the foot of a page. Every
 * other element is kept whole and moves to the next page if it doesn't fit, and a {@link Title} moves
 * with whatever follows it. The arcanum puts a small gap between elements, but none after a title.
 *
 * <p>
 * Elements are measured in the page's writing area, which is {@link PageLayout#PAGE_WIDTH} by
 * {@link PageLayout#PAGE_HEIGHT} pixels. Everything but text and titles is centred across it.
 */
public sealed interface PageElement {

    /**
     * A heading, centred, in full-size text, with a separator line under it if wanted.
     *
     * @param text      the heading
     * @param separator whether to draw a line under it
     */
    record Title(ArcanumText text, boolean separator) implements PageElement {

        /** A heading with a separator line under it. */
        public Title(ArcanumText text) {
            this(text, true);
        }
    }

    /**
     * A paragraph of body text, in the arcanum's smaller ink, wrapped to the page. Colours and styles
     * in a component are kept.
     *
     * @param text the paragraph
     */
    record Text(ArcanumText text) implements PageElement {

        public static Text of(String text) {
            return new Text(new ArcanumText(text));
        }

        public static Text of(Component text) {
            return new Text(new ArcanumText(text));
        }
    }

    /**
     * A bulleted list, one bullet per point. A point that wraps is indented under its bullet.
     *
     * @param points the points, in order
     */
    record Bullets(List<ArcanumText> points) implements PageElement {

        public Bullets {
            points = List.copyOf(points);
        }
    }

    /**
     * A picture: a region of a texture, drawn at its own size times {@code scale}.
     *
     * @param texture       the texture, e.g. {@code mymod:textures/gui/arcanum/ritual.png}
     * @param u             the region's left in the texture
     * @param v             the region's top in the texture
     * @param width         the region's width
     * @param height        the region's height
     * @param textureWidth  the texture's width
     * @param textureHeight the texture's height
     * @param scale         how much bigger or smaller to draw it; 1 for its own size
     */
    record Image(ResourceLocation texture, int u, int v, int width, int height, int textureWidth,
                 int textureHeight, float scale)
            implements PageElement {

        /** A region of a texture, drawn at its own size. */
        public Image(ResourceLocation texture, int u, int v, int width, int height, int textureWidth,
                     int textureHeight) {
            this(texture, u, v, width, height, textureWidth, textureHeight, 1);
        }

        /** A region of a 256 by 256 texture, drawn at its own size. */
        public Image(ResourceLocation texture, int u, int v, int width, int height) {
            this(texture, u, v, width, height, 256, 256);
        }

        /** The width it is drawn at. */
        public int drawnWidth() {
            return Math.round(width * scale);
        }

        /** The height it is drawn at. */
        public int drawnHeight() {
            return Math.round(height * scale);
        }
    }

    /**
     * Items on a backdrop, e.g. a recipe drawn by hand. Hovering an item shows its tooltip.
     *
     * @param display the backdrop and items
     */
    record Display(RecipeDisplay display) implements PageElement {}

    /**
     * A recipe: its result in a frame, with the recipe drawn below it by the display registered for
     * its type. A recipe that can't be found is shown as a line of red text instead.
     *
     * @param recipeId the recipe's id
     */
    record Recipe(ResourceLocation recipeId) implements PageElement {}

    /**
     * Empty space. Dropped at the top of a page.
     *
     * @param height the space's height
     */
    record Spacer(int height) implements PageElement {}

    /** Starts a new page, unless the current one is still empty. */
    record PageBreak() implements PageElement {}

    /**
     * Anything the other elements can't show, drawn by the mod: e.g. an animated or interactive
     * picture. It is kept whole, and given the page's full width.
     *
     * @param height   the element's height, no taller than {@link PageLayout#PAGE_HEIGHT}
     * @param renderer draws the element
     */
    record Custom(int height, Renderer renderer) implements PageElement {}

    /** Draws a {@link Custom} element. */
    @FunctionalInterface
    interface Renderer {

        /**
         * Draws the element.
         *
         * @param x the element's left, which is the left of the page's writing area
         * @param y the element's top
         */
        void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick);

        /**
         * Draws the tooltip for whatever is under the mouse, if anything. Called after the rest of
         * the screen is drawn, so the tooltip goes on top.
         *
         * @param x the element's left, which is the left of the page's writing area
         * @param y the element's top
         */
        default void renderTooltip(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {}
    }
}
