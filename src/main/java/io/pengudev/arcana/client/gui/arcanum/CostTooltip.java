package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

import org.joml.Matrix4f;

/**
 * A tooltip line for one aspect of a locked entry's research point cost: a tick if the player has
 * enough points or a cross if not, the aspect's icon, then how many it costs and how many the
 * player has.
 */
public record CostTooltip(Aspect aspect, int cost, int have) implements TooltipComponent {

    private static final int ICON_WIDTH = 8;
    private static final int ICON_HEIGHT = 9;
    private static final int ASPECT_SIZE = 10;
    private static final int GAP = 3;

    public boolean met() {
        return have >= cost;
    }

    private Component text() {
        return ArcanumGuiText.COST.text(aspect.getDescription(), cost, have);
    }

    private static ResourceLocation texture(Aspect aspect) {
        ResourceLocation id = aspect.id();
        return new ResourceLocation(id == null ? "arcana" : id.getNamespace(),
                "textures/aspect/" + (id == null ? "empty" : id.getPath()) + ".png");
    }

    /** Draws a {@link CostTooltip}; registered for it in the client setup. */
    public record Client(CostTooltip tooltip) implements ClientTooltipComponent {

        @Override
        public int getHeight() {
            return ASPECT_SIZE + 1;
        }

        @Override
        public int getWidth(Font font) {
            return ICON_WIDTH + GAP + ASPECT_SIZE + GAP + font.width(tooltip.text());
        }

        @Override
        public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
            font.drawInBatch(tooltip.text(), x + ICON_WIDTH + GAP + ASPECT_SIZE + GAP, y + 1,
                    tooltip.met() ? 0xAAFFAA : 0xFFAAAA, true, matrix, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            graphics.blit(ArcanumTextures.BOOK, x, y, tooltip.met() ? 0 : ICON_WIDTH, 247, ICON_WIDTH, ICON_HEIGHT);
            graphics.blit(texture(tooltip.aspect()), x + ICON_WIDTH + GAP, y, ASPECT_SIZE, ASPECT_SIZE, 0, 0, 16, 16,
                    16, 16);
        }
    }
}
