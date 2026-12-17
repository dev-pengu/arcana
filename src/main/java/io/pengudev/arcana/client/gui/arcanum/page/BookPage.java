package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.client.arcanum.PageLayout;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * One physical page of the open arcanum, laid out and ready to draw. An entry page can take up
 * several, when its text doesn't fit on one.
 *
 * @see PageComposer
 */
public interface BookPage {

    /** The width of the writing area of a page. */
    int WIDTH = PageLayout.PAGE_WIDTH;
    /** The height of the writing area of a page, above the row of buttons at its foot. */
    int HEIGHT = PageLayout.PAGE_HEIGHT;

    /**
     * Draws the page.
     *
     * @param x the left of the page's writing area
     * @param y the top of the page's writing area
     */
    void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick);

    /**
     * Draws the tooltip for whatever is under the mouse on the page, if anything. Called after
     * everything else is drawn, so tooltips go on top.
     *
     * @param x the left of the page's writing area
     * @param y the top of the page's writing area
     */
    default void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {}
}
