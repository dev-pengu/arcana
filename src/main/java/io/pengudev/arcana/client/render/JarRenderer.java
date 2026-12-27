package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

/**
 * Draws a jar's essentia as a block of fluid in the aspect's colour, as high as the jar is full, and its label: a
 * square of parchment on its side with the aspect's ink icon.
 */
public class JarRenderer implements BlockEntityRenderer<JarBlockEntity> {

    private static final ResourceLocation FLUID_TOP = Constants.resource("textures/models/parts/fluid_top.png");
    private static final ResourceLocation FLUID_SIDE = Constants.resource("textures/models/parts/fluid_side.png");
    private static final ResourceLocation FLUID_BOTTOM = Constants.resource("textures/models/parts/fluid_bottom.png");
    private static final ResourceLocation LABEL = Constants.resource("textures/models/parts/jar_label.png");

    private static final float PX = 1 / 16F;
    private static final float FLUID_MIN = 4 * PX;
    private static final float FLUID_MAX = 12 * PX;
    private static final float FLUID_BOTTOM_Y = 1 * PX;
    private static final float FLUID_FULL_HEIGHT = 10 * PX;
    private static final int FLUID_ALPHA = 0xD0;
    private static final float GLASS_FACE = 5 * PX;
    private static final float LABEL_HALF = 3 * PX;
    private static final float LABEL_BOTTOM = 3 * PX;
    private static final float ICON_HALF = 2 * PX;

    public JarRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(JarBlockEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
                       int overlay) {
        float fill = jar.shownFill(partialTick);
        if (fill > 0.001F && jar.getAspect() != Aspect.EMPTY) {
            renderFluid(jar.getAspect(), fill, pose, buffers, light);
        }
        if (jar.isCreative()) {
            renderShimmer(pose, buffers);
        }
        Direction side = jar.getLabelSide();
        if (side != null) {
            renderLabel(jar.getLabelAspect(), side, pose, buffers, light);
        }
    }

    private static void renderShimmer(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(ShimmerRenderType.SHIMMER);
        Matrix4f matrix = pose.last().pose();
        float out = 0.002F;
        shimmerBox(consumer, matrix, 3 * PX - out, -out, 3 * PX - out, 13 * PX + out, 12 * PX, 13 * PX + out);
        shimmerBox(consumer, matrix, 5 * PX - out, 12 * PX, 5 * PX - out, 11 * PX + out, 14 * PX + out,
                11 * PX + out);
    }

    private static void shimmerBox(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float z0, float x1,
                                   float y1, float z1) {
        float[][] faces = {
                { x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0 }, // north
                { x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1 }, // south
                { x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0 }, // west
                { x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1 }, // east
                { x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0 }, // up
                { x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1 }, // down
        };
        float[] us = { 0, 0, 1, 1 };
        float[] vs = { 1, 0, 0, 1 };
        for (float[] face : faces) {
            for (int corner = 0; corner < 4; corner++) {
                consumer.vertex(matrix, face[corner * 3], face[corner * 3 + 1], face[corner * 3 + 2])
                        .uv(us[corner], vs[corner]).endVertex();
            }
        }
    }

    private static void renderFluid(Aspect aspect, float fill, PoseStack pose, MultiBufferSource buffers,
                                    int light) {
        ColorRange colors = aspect.colors();
        int rgb = colors == null ? 0xFFFFFF : colors.get(2);
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        float lo = FLUID_MIN;
        float hi = FLUID_MAX;
        float bottom = FLUID_BOTTOM_Y;
        float top = bottom + FLUID_FULL_HEIGHT * Math.min(fill, 1);
        float vTop = 1 - (top - bottom) / FLUID_FULL_HEIGHT;
        PoseStack.Pose last = pose.last();

        VertexConsumer topFace = buffers.getBuffer(RenderType.entityTranslucentCull(FLUID_TOP));
        quad(topFace, last, r, g, b, FLUID_ALPHA, light, 0, 1, 0,
                lo, top, hi, 0, 1,
                hi, top, hi, 1, 1,
                hi, top, lo, 1, 0,
                lo, top, lo, 0, 0);

        VertexConsumer bottomFace = buffers.getBuffer(RenderType.entityTranslucentCull(FLUID_BOTTOM));
        quad(bottomFace, last, r, g, b, FLUID_ALPHA, light, 0, -1, 0,
                lo, bottom, lo, 0, 0,
                hi, bottom, lo, 1, 0,
                hi, bottom, hi, 1, 1,
                lo, bottom, hi, 0, 1);

        VertexConsumer sides = buffers.getBuffer(RenderType.entityTranslucentCull(FLUID_SIDE));
        // North (-Z)
        quad(sides, last, r, g, b, FLUID_ALPHA, light, 0, 0, -1,
                hi, bottom, lo, 0, 1,
                lo, bottom, lo, 1, 1,
                lo, top, lo, 1, vTop,
                hi, top, lo, 0, vTop);
        // South (+Z)
        quad(sides, last, r, g, b, FLUID_ALPHA, light, 0, 0, 1,
                lo, bottom, hi, 0, 1,
                hi, bottom, hi, 1, 1,
                hi, top, hi, 1, vTop,
                lo, top, hi, 0, vTop);
        // West (-X)
        quad(sides, last, r, g, b, FLUID_ALPHA, light, -1, 0, 0,
                lo, bottom, lo, 0, 1,
                lo, bottom, hi, 1, 1,
                lo, top, hi, 1, vTop,
                lo, top, lo, 0, vTop);
        // East (+X)
        quad(sides, last, r, g, b, FLUID_ALPHA, light, 1, 0, 0,
                hi, bottom, hi, 0, 1,
                hi, bottom, lo, 1, 1,
                hi, top, lo, 1, vTop,
                hi, top, hi, 0, vTop);
    }

    private static void renderLabel(Aspect aspect, Direction side, PoseStack pose, MultiBufferSource buffers,
                                    int light) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
        PoseStack.Pose last = pose.last();

        float z = GLASS_FACE + 0.002F;
        VertexConsumer label = buffers.getBuffer(RenderType.entityCutoutNoCull(LABEL));
        quad(label, last, 255, 255, 255, 255, light, 0, 0, 1,
                -LABEL_HALF, LABEL_BOTTOM, z, 0, 1,
                LABEL_HALF, LABEL_BOTTOM, z, 1, 1,
                LABEL_HALF, LABEL_BOTTOM + 2 * LABEL_HALF, z, 1, 0,
                -LABEL_HALF, LABEL_BOTTOM + 2 * LABEL_HALF, z, 0, 0);

        if (aspect != null) {
            float iconZ = z + 0.002F;
            float iconBottom = LABEL_BOTTOM + LABEL_HALF - ICON_HALF;
            VertexConsumer icon = buffers.getBuffer(RenderType.entityCutoutNoCull(AspectDisplay.paperIcon(aspect)));
            quad(icon, last, 255, 255, 255, 255, light, 0, 0, 1,
                    -ICON_HALF, iconBottom, iconZ, 0, 1,
                    ICON_HALF, iconBottom, iconZ, 1, 1,
                    ICON_HALF, iconBottom + 2 * ICON_HALF, iconZ, 1, 0,
                    -ICON_HALF, iconBottom + 2 * ICON_HALF, iconZ, 0, 0);
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int r, int g, int b, int a, int light,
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
