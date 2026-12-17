package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * A tooltip part showing aspects: each one's icon with its count in the corner, as items show
 * theirs, in rows of {@link #PER_ROW}.
 *
 * @param aspects the aspects to show
 */
public record AspectListTooltip(AspectList aspects) implements TooltipComponent {

    private static final int PER_ROW = 6;
    private static final int ICON_SIZE = 16;
    private static final int STEP = 18;
    private static final int COUNT_COLOR = 0xFFFFFFFF;

    /** Draws an {@link AspectListTooltip}; registered for it in the client setup. */
    public record Client(AspectListTooltip tooltip) implements ClientTooltipComponent {

        private int rows() {
            return (tooltip.aspects().size() + PER_ROW - 1) / PER_ROW;
        }

        @Override
        public int getHeight() {
            return rows() * STEP + 2;
        }

        @Override
        public int getWidth(Font font) {
            return Math.min(tooltip.aspects().size(), PER_ROW) * STEP;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            int i = 0;
            for (AspectStack stack : tooltip.aspects()) {
                int iconX = x + i % PER_ROW * STEP;
                int iconY = y + i / PER_ROW * STEP + 1;
                graphics.blit(icon(stack.getAspect()), iconX, iconY, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE,
                        ICON_SIZE);
                String count = String.valueOf((int) stack.getAmount());
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.drawString(font, count, iconX + ICON_SIZE + 1 - font.width(count), iconY + ICON_SIZE - 7,
                        COUNT_COLOR, true);
                graphics.pose().popPose();
                i++;
            }
        }

        private static ResourceLocation icon(Aspect aspect) {
            ResourceLocation id = aspect.id();
            return Constants.resource(id == null ? "arcana" : id.getNamespace(),
                    "textures/aspect/" + (id == null ? "empty" : id.getPath()) + ".png");
        }
    }
}
