package io.pengudev.arcana.client.gui.arcanum;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

import org.joml.Matrix4f;

/** A tooltip line for one prerequisite of a locked entry: a tick or cross, then its name. */
public record PrerequisiteTooltip(Component name, boolean met) implements TooltipComponent {

    private static final int ICON_WIDTH = 8;
    private static final int ICON_HEIGHT = 9;
    private static final int GAP = 3;

    public record Client(PrerequisiteTooltip tooltip) implements ClientTooltipComponent {

        @Override
        public int getHeight() {
            return ICON_HEIGHT + 1;
        }

        @Override
        public int getWidth(Font font) {
            return ICON_WIDTH + GAP + font.width(tooltip.name());
        }

        @Override
        public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
            font.drawInBatch(tooltip.name(), x + ICON_WIDTH + GAP, y + 1, tooltip.met() ? 0xAAFFAA : 0xFFAAAA, true,
                    matrix, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            graphics.blit(ArcanumTextures.BOOK, x, y, tooltip.met() ? 0 : ICON_WIDTH, 247, ICON_WIDTH, ICON_HEIGHT);
        }
    }
}
