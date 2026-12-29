package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Essentia drawn as a block of fluid in its aspect's color, filling a box inside a glass container from the bottom up.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EssentiaFluid {

    private static final ResourceLocation TOP = Constants.resource("textures/models/parts/fluid_top.png");
    private static final ResourceLocation SIDE = Constants.resource("textures/models/parts/fluid_side.png");
    private static final ResourceLocation BOTTOM = Constants.resource("textures/models/parts/fluid_bottom.png");
    private static final int ALPHA = 0xD0;

    /**
     * Draws the fluid in the box from {@code (x0, bottom, z0)} to {@code (x1, bottom + fullHeight, z1)}, in block
     * coordinates, filled to {@code fill} of its height.
     *
     * @param fill how full, 0 to 1
     */
    public static void render(Aspect aspect, float fill, PoseStack pose, MultiBufferSource buffers, int light,
                              float x0, float z0, float x1, float z1, float bottom, float fullHeight) {
        ColorRange colors = aspect.colors();
        int rgb = colors == null ? 0xFFFFFF : colors.get(2);
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        float top = bottom + fullHeight * Math.min(fill, 1);
        float vTop = 1 - (top - bottom) / fullHeight;
        PoseStack.Pose last = pose.last();

        VertexConsumer topFace = buffers.getBuffer(RenderType.entityTranslucentCull(TOP));
        quad(topFace, last, r, g, b, ALPHA, light, 0, 1, 0,
                x0, top, z1, 0, 1,
                x1, top, z1, 1, 1,
                x1, top, z0, 1, 0,
                x0, top, z0, 0, 0);

        VertexConsumer bottomFace = buffers.getBuffer(RenderType.entityTranslucentCull(BOTTOM));
        quad(bottomFace, last, r, g, b, ALPHA, light, 0, -1, 0,
                x0, bottom, z0, 0, 0,
                x1, bottom, z0, 1, 0,
                x1, bottom, z1, 1, 1,
                x0, bottom, z1, 0, 1);

        VertexConsumer sides = buffers.getBuffer(RenderType.entityTranslucentCull(SIDE));
        // North (-Z)
        quad(sides, last, r, g, b, ALPHA, light, 0, 0, -1,
                x1, bottom, z0, 0, 1,
                x0, bottom, z0, 1, 1,
                x0, top, z0, 1, vTop,
                x1, top, z0, 0, vTop);
        // South (+Z)
        quad(sides, last, r, g, b, ALPHA, light, 0, 0, 1,
                x0, bottom, z1, 0, 1,
                x1, bottom, z1, 1, 1,
                x1, top, z1, 1, vTop,
                x0, top, z1, 0, vTop);
        // West (-X)
        quad(sides, last, r, g, b, ALPHA, light, -1, 0, 0,
                x0, bottom, z0, 0, 1,
                x0, bottom, z1, 1, 1,
                x0, top, z1, 1, vTop,
                x0, top, z0, 0, vTop);
        // East (+X)
        quad(sides, last, r, g, b, ALPHA, light, 1, 0, 0,
                x1, bottom, z1, 0, 1,
                x1, bottom, z0, 1, 1,
                x1, top, z0, 1, vTop,
                x1, top, z1, 0, vTop);
    }

    static void quad(VertexConsumer consumer, PoseStack.Pose pose, int r, int g, int b, int a, int light,
                     float nx, float ny, float nz, float... corners) {
        for (int i = 0; i < 4; i++) {
            int at = i * 5;
            consumer.vertex(pose.pose(), corners[at], corners[at + 1], corners[at + 2])
                    .color(r, g, b, a)
                    .uv(corners[at + 3], corners[at + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.normal(), nx, ny, nz)
                    .endVertex();
        }
    }
}
