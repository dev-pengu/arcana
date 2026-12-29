package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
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

    private static final ResourceLocation LABEL = Constants.resource("textures/models/parts/jar_label.png");

    private static final float PX = 1 / 16F;
    private static final float FLUID_MIN = 4 * PX;
    private static final float FLUID_MAX = 12 * PX;
    private static final float FLUID_BOTTOM_Y = 1 * PX;
    private static final float FLUID_FULL_HEIGHT = 10 * PX;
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
            EssentiaFluid.render(jar.getAspect(), fill, pose, buffers, light, FLUID_MIN, FLUID_MIN, FLUID_MAX,
                    FLUID_MAX,
                    FLUID_BOTTOM_Y, FLUID_FULL_HEIGHT);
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

    private static void renderLabel(Aspect aspect, Direction side, PoseStack pose, MultiBufferSource buffers,
                                    int light) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
        PoseStack.Pose last = pose.last();

        float z = GLASS_FACE + 0.002F;
        VertexConsumer label = buffers.getBuffer(RenderType.entityCutoutNoCull(LABEL));
        EssentiaFluid.quad(label, last, 255, 255, 255, 255, light, 0, 0, 1,
                -LABEL_HALF, LABEL_BOTTOM, z, 0, 1,
                LABEL_HALF, LABEL_BOTTOM, z, 1, 1,
                LABEL_HALF, LABEL_BOTTOM + 2 * LABEL_HALF, z, 1, 0,
                -LABEL_HALF, LABEL_BOTTOM + 2 * LABEL_HALF, z, 0, 0);

        if (aspect != null) {
            float iconZ = z + 0.002F;
            float iconBottom = LABEL_BOTTOM + LABEL_HALF - ICON_HALF;
            VertexConsumer icon = buffers.getBuffer(RenderType.entityCutoutNoCull(AspectDisplay.paperIcon(aspect)));
            EssentiaFluid.quad(icon, last, 255, 255, 255, 255, light, 0, 0, 1,
                    -ICON_HALF, iconBottom, iconZ, 0, 1,
                    ICON_HALF, iconBottom, iconZ, 1, 1,
                    ICON_HALF, iconBottom + 2 * ICON_HALF, iconZ, 1, 0,
                    -ICON_HALF, iconBottom + 2 * ICON_HALF, iconZ, 0, 0);
        }
        pose.popPose();
    }
}
