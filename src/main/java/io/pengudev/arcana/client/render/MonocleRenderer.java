package io.pengudev.arcana.client.render;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.MonocleItem;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MonocleRenderer {

    public static final ResourceLocation TEXTURE = Constants.parseResource(MonocleItem.WORN_TEXTURE);

    private static final float SCALE = 3.5F / 8;
    private static final float EYE_X = 2;
    private static final float EYE_Y = -3.5F;
    private static final float RING_X = 9;
    private static final float RING_Y = 7;
    private static final float Z_OFFSET = -4.6F;

    private static final ArmorModel ARMOR_MODEL = new ArmorModel();

    public static Model armorModel(HumanoidModel<?> original) {
        ARMOR_MODEL.head = original.head;
        return ARMOR_MODEL;
    }

    public static void renderLens(PoseStack pose, ModelPart head, VertexConsumer buffer, int light, int overlay,
                                  float red, float green, float blue, float alpha) {
        if (!head.visible) {
            return;
        }
        pose.pushPose();
        head.translateAndRotate(pose);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        float x0 = (EYE_X - RING_X * SCALE) / 16;
        float y0 = (EYE_Y - RING_Y * SCALE) / 16;
        float x1 = x0 + 16 * SCALE / 16;
        float y1 = y0 + 16 * SCALE / 16;
        float z = Z_OFFSET / 16;
        vertex(buffer, matrix, normal, x0, y0, z, 0, 0, light, overlay, red, green, blue, alpha);
        vertex(buffer, matrix, normal, x0, y1, z, 0, 1, light, overlay, red, green, blue, alpha);
        vertex(buffer, matrix, normal, x1, y1, z, 1, 1, light, overlay, red, green, blue, alpha);
        vertex(buffer, matrix, normal, x1, y0, z, 1, 0, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Matrix3f normal, float x, float y, float z,
                               float u, float v, int light, int overlay, float red, float green, float blue,
                               float alpha) {
        buffer.vertex(matrix, x, y, z).color(red, green, blue, alpha).uv(u, v).overlayCoords(overlay).uv2(light)
                .normal(normal, 0, 0, -1).endVertex();
    }

    private static final class ArmorModel extends Model {

        private ModelPart head;

        private ArmorModel() {
            super(RenderType::armorCutoutNoCull);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red,
                                   float green, float blue, float alpha) {
            if (head != null) {
                renderLens(pose, head, buffer, light, overlay, red, green, blue, alpha);
            }
        }
    }
}
