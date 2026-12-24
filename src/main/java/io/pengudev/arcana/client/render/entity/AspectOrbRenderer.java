package io.pengudev.arcana.client.render.entity;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.entity.AspectOrb;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Draws an {@link AspectOrb} as an experience orb, its color pulsing through the shades of its aspect, the way
 * experience orbs pulse between green and yellow.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AspectOrbRenderer extends EntityRenderer<AspectOrb> {

    private static final ResourceLocation TEXTURE = Constants.resource(ResourceLocation.DEFAULT_NAMESPACE,
            "textures/entity/experience_orb.png");
    private static final RenderType RENDER_TYPE = RenderType.itemEntityTranslucentCull(TEXTURE);
    private static final int DARK_SHADE = 1;
    private static final int LIGHT_SHADE = 3;

    public AspectOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.15F;
        shadowStrength = 0.75F;
    }

    @Override
    protected int getBlockLightLevel(AspectOrb orb, BlockPos pos) {
        return Mth.clamp(super.getBlockLightLevel(orb, pos) + 7, 0, 15);
    }

    @Override
    public void render(AspectOrb orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        Aspect aspect = orb.getAspect();
        if (aspect == null) {
            return;
        }
        pose.pushPose();
        int icon = orb.getIcon();
        float u0 = (icon % 4 * 16) / 64F;
        float u1 = (icon % 4 * 16 + 16) / 64F;
        float v0 = (icon / 4 * 16) / 64F;
        float v1 = (icon / 4 * 16 + 16) / 64F;
        float pulse = (Mth.sin((orb.tickCount + partialTick) / 2F) + 1) / 2;
        ColorRange colors = aspect.colors();
        int color = lerpColor(colors.get(DARK_SHADE), colors.get(LIGHT_SHADE), pulse);
        int r = FastColor.ARGB32.red(color);
        int g = FastColor.ARGB32.green(color);
        int b = FastColor.ARGB32.blue(color);
        pose.translate(0, 0.1F, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(0.3F, 0.3F, 0.3F);
        VertexConsumer consumer = buffers.getBuffer(RENDER_TYPE);
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        vertex(consumer, matrix, normal, -0.5F, -0.25F, r, g, b, u0, v1, light);
        vertex(consumer, matrix, normal, 0.5F, -0.25F, r, g, b, u1, v1, light);
        vertex(consumer, matrix, normal, 0.5F, 0.75F, r, g, b, u1, v0, light);
        vertex(consumer, matrix, normal, -0.5F, 0.75F, r, g, b, u0, v0, light);
        pose.popPose();
        super.render(orb, yaw, partialTick, pose, buffers, light);
    }

    private static int lerpColor(int from, int to, float delta) {
        int r = Mth.floor(Mth.lerp(delta, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int g = Mth.floor(Mth.lerp(delta, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int b = Mth.floor(Mth.lerp(delta, from & 0xFF, to & 0xFF));
        return (r << 16) | (g << 8) | b;
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, int r,
                               int g, int b, float u, float v, int light) {
        consumer.vertex(matrix, x, y, 0).color(r, g, b, 128).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(normal, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(AspectOrb orb) {
        return TEXTURE;
    }
}
