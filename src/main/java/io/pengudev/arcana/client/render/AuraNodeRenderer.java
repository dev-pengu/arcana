package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.NodeSight;
import io.pengudev.arcana.node.NodeModifier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws an aura node as camera-facing layers of its type's animated texture.
 *
 * <p>
 * Seen whole (with a scanner), each aspect is a layer in that aspect's color, larger for a bigger maximum and
 * brighter the fuller it is, the layers turning against each other. Over them sits a small core in the
 * type's color. Bright and fading nodes get an extra layer of their own texture, and pale nodes are dimmer.
 *
 * <p>
 * Otherwise the node is only a small, faint shimmer in the blended color of its aspects, which now and then
 * twinkles.
 */
public class AuraNodeRenderer implements BlockEntityRenderer<AuraNodeBlockEntity> {

    private static final ResourceLocation BRIGHT = Constants.resource("textures/node/bright_node.png");
    private static final ResourceLocation FADING = Constants.resource("textures/node/fading_node.png");

    private static final float LARGE_MAX = 50;
    private static final float PALE_ALPHA = 0.6F;
    private static final float DARK_LUMINANCE = 0.3F;
    private static final int TWINKLE_PERIOD = 90;
    private static final int TWINKLE_LENGTH = 8;

    public AuraNodeRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(AuraNodeBlockEntity node, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (node.getLevel() == null) {
            return;
        }
        float ticks = node.getLevel().getGameTime() + partialTick;
        int seed = node.getBlockPos().hashCode();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        if (NodeSight.canSeeNodes(Minecraft.getInstance().player)) {
            renderWhole(node, ticks, seed, pose, buffers);
        } else {
            renderShimmer(node, ticks, seed, pose, buffers);
        }
        pose.popPose();
    }

    private static void renderWhole(AuraNodeBlockEntity node, float ticks, int seed, PoseStack pose,
                                    MultiBufferSource buffers) {
        ResourceLocation texture = node.getNodeType().texture();
        float dim = node.getModifier() == NodeModifier.PALE ? PALE_ALPHA : 1;
        List<Aspect> aspects = node.getAspects();
        for (int i = 0; i < aspects.size(); i++) {
            Aspect aspect = aspects.get(i);
            int max = node.getMaxVis(aspect);
            float fill = max <= 0 ? 0 : Mth.clamp(node.getVis(aspect) / max, 0, 1);
            float size = (0.5F + 0.5F * Math.min(1, max / LARGE_MAX)) * (0.6F + 0.4F * fill);
            float alpha = (0.3F + 0.5F * fill) * dim;
            float spin = ticks * (i % 2 == 0 ? 0.6F : -0.6F) + i * 47 + seed % 360;
            layer(pose, buffers, texture, color(aspect), alpha, size, spin, ticks, i * 3);
        }
        layer(pose, buffers, texture, node.getNodeType().color(), 0.9F * dim, 0.35F, -ticks * 0.3F, ticks, 0);
        if (node.getModifier() == NodeModifier.BRIGHT) {
            layer(pose, buffers, BRIGHT, 0xFFFFFF, 0.5F, 1.1F, ticks * 0.2F, ticks, 0);
        } else if (node.getModifier() == NodeModifier.FADING) {
            layer(pose, buffers, FADING, 0xFFFFFF, 0.35F, 0.9F, -ticks * 0.2F, ticks, 0);
        }
    }

    private static void renderShimmer(AuraNodeBlockEntity node, float ticks, int seed, PoseStack pose,
                                      MultiBufferSource buffers) {
        float alpha = 0.1F + 0.08F * Mth.sin(ticks * 0.12F + seed);
        if (Math.floorMod((int) ticks + seed, TWINKLE_PERIOD) < TWINKLE_LENGTH) {
            alpha += 0.12F;
        }
        float size = 0.22F + 0.04F * Mth.sin(ticks * 0.07F + seed * 0.5F);
        layer(pose, buffers, node.getNodeType().texture(), blendedColor(node), Math.max(0, alpha), size,
                ticks * 0.4F, ticks, 0);
    }

    private static void layer(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int rgb,
                              float alpha, float size, float angle, float ticks, int frameOffset) {
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int a = Mth.clamp((int) (alpha * 255), 0, 255);
        boolean dark = (0.299F * r + 0.587F * g + 0.114F * b) / 255 < DARK_LUMINANCE;
        RenderType type = dark ? NodeRenderTypes.dark(texture) : NodeRenderTypes.glowing(texture);
        float[] v = NodeTextures.animation(texture).frameV(ticks, frameOffset);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.scale(size, size, size);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = buffers.getBuffer(type);
        consumer.vertex(matrix, -0.5F, -0.5F, 0).color(r, g, b, a).uv(0, v[1]).endVertex();
        consumer.vertex(matrix, 0.5F, -0.5F, 0).color(r, g, b, a).uv(1, v[1]).endVertex();
        consumer.vertex(matrix, 0.5F, 0.5F, 0).color(r, g, b, a).uv(1, v[0]).endVertex();
        consumer.vertex(matrix, -0.5F, 0.5F, 0).color(r, g, b, a).uv(0, v[0]).endVertex();
        pose.popPose();
    }

    private static int color(Aspect aspect) {
        ColorRange colors = aspect.colors();
        return colors == null ? 0xFFFFFF : colors.get(2);
    }

    private static int blendedColor(AuraNodeBlockEntity node) {
        List<Aspect> aspects = node.getAspects();
        if (aspects.isEmpty()) {
            return node.getNodeType().color();
        }
        int r = 0;
        int g = 0;
        int b = 0;
        for (Aspect aspect : aspects) {
            int rgb = color(aspect);
            r += rgb >> 16 & 0xFF;
            g += rgb >> 8 & 0xFF;
            b += rgb & 0xFF;
        }
        int n = aspects.size();
        return (r / n) << 16 | (g / n) << 8 | (b / n);
    }
}
