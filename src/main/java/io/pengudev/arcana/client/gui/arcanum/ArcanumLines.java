package io.pengudev.arcana.client.gui.arcanum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.FastColor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.joml.Matrix4f;

/** Draws the lines joining entries in a research tab. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanumLines {

    private static final float WIDTH = 1.0F;
    private static final float STEP = 2.0F;

    /**
     * Draws a curve from one point to another, as a quadratic Bézier bending around the corner of
     * an elbow: it sets off horizontally and arrives vertically. Points in the same row or column
     * get a straight line.
     */
    public static void drawCurve(GuiGraphics graphics, float fromX, float fromY, float toX, float toY, int color) {
        float cornerX = toX;
        float cornerY = fromY;
        if (fromX == toX || fromY == toY) {
            cornerX = (fromX + toX) / 2;
            cornerY = (fromY + toY) / 2;
        }
        float length = Math.abs(toX - fromX) + Math.abs(toY - fromY);
        int steps = Math.max(1, (int) Math.ceil(length / STEP));

        graphics.flush();
        Matrix4f matrix = graphics.pose().last().pose();
        int red = FastColor.ARGB32.red(color);
        int green = FastColor.ARGB32.green(color);
        int blue = FastColor.ARGB32.blue(color);
        int alpha = FastColor.ARGB32.alpha(color);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            float u = 1.0F - t;
            float x = u * u * fromX + 2 * u * t * cornerX + t * t * toX;
            float y = u * u * fromY + 2 * u * t * cornerY + t * t * toY;
            float dx = 2 * u * (cornerX - fromX) + 2 * t * (toX - cornerX);
            float dy = 2 * u * (cornerY - fromY) + 2 * t * (toY - cornerY);
            float scale = WIDTH / 2 / (float) Math.max(Math.sqrt(dx * dx + dy * dy), 1.0E-4);
            float offsetX = -dy * scale;
            float offsetY = dx * scale;
            buffer.vertex(matrix, x + offsetX, y + offsetY, 0).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, x - offsetX, y - offsetY, 0).color(red, green, blue, alpha).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
