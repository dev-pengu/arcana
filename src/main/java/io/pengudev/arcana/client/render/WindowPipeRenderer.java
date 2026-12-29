package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.blockentity.EssentiaWindowPipeBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the essentia in a window pipe as fluid in the aspect's colour: in its middle and along each joined arm,
 * just inside the glass. Lying pieces fill up from the bottom as the pipe fills; upright arms show whenever there's
 * essentia.
 */
public class WindowPipeRenderer implements BlockEntityRenderer<EssentiaWindowPipeBlockEntity> {

    private static final ResourceLocation FLUID = Constants.resource("textures/block/essentia_window_grayscale.png");
    private static final float PX = 1 / 16F;
    private static final int ALPHA = 0xD0;

    public WindowPipeRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(EssentiaWindowPipeBlockEntity pipe, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        float fill = pipe.shownFill(partialTick);
        Aspect aspect = pipe.getAspect();
        if (fill < 0.01F || aspect == Aspect.EMPTY) {
            return;
        }
        ColorRange colors = aspect.colors();
        int rgb = colors == null ? 0xFFFFFF : colors.get(2);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(FLUID));
        BlockState state = pipe.getBlockState();

        box(consumer, pose, rgb, light, 4.1F, 4.1F, 4.1F, 11.9F, 4.1F + 7.8F * fill, 11.9F, 6, 6, 10, 10);
        for (Direction side : Direction.values()) {
            if (!EssentiaPipeBlock.isConnected(state, side)) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            if (side.getAxis().isHorizontal()) {
                pose.mulPose(Axis.YP.rotationDegrees(-((side.toYRot() + 180) % 360)));
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(side == Direction.UP ? 90 : -90));
            }
            pose.translate(-0.5, -0.5, -0.5);
            float top = side.getAxis().isHorizontal() ? 6.1F + 3.8F * fill : 9.9F;
            box(consumer, pose, rgb, light, 6.1F, 6.1F, 0.1F, 9.9F, top, 5.9F, 1.5F, 7, 4.5F, 9);
            pose.popPose();
        }
    }

    private static void box(VertexConsumer consumer, PoseStack pose, int rgb, int light, float x0, float y0,
                            float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        float ax = x0 * PX, ay = y0 * PX, az = z0 * PX, bx = x1 * PX, by = y1 * PX, bz = z1 * PX;
        float minU = u0 / 16, minV = v0 / 16, maxU = u1 / 16, maxV = v1 / 16;
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
        // Up, down, north, south, west, east: corners counter-clockwise seen from outside
        float[][] faces = {
                { ax, by, bz, bx, by, bz, bx, by, az, ax, by, az, 0, 1, 0 },
                { ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz, 0, -1, 0 },
                { bx, ay, az, ax, ay, az, ax, by, az, bx, by, az, 0, 0, -1 },
                { ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz, 0, 0, 1 },
                { ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az, -1, 0, 0 },
                { bx, ay, bz, bx, ay, az, bx, by, az, bx, by, bz, 1, 0, 0 } };
        float[][] uvs = { { minU, maxV }, { maxU, maxV }, { maxU, minV }, { minU, minV } };
        for (float[] face : faces) {
            for (int corner = 0; corner < 4; corner++) {
                consumer.vertex(matrix, face[corner * 3], face[corner * 3 + 1], face[corner * 3 + 2])
                        .color(r, g, b, ALPHA)
                        .uv(uvs[corner][0], uvs[corner][1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(normal, face[12], face[13], face[14])
                        .endVertex();
            }
        }
    }
}
