package io.pengudev.arcana.client.gui;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.joml.Matrix4f;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GhostItemRenderer {

    private static final int FULL_BRIGHT = 0xF000F0;

    /**
     * Draws the item like {@link GuiGraphics#renderItem(ItemStack, int, int)}, but with the given opacity.
     *
     * @param alpha from 0, invisible, to 1, solid
     */
    public static void render(GuiGraphics graphics, ItemStack stack, int x, int y, float alpha) {
        if (stack.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getItemRenderer().getModel(stack, minecraft.level, minecraft.player, 0);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 8, y + 8, 150);
        pose.mulPoseMatrix(new Matrix4f().scaling(1, -1, 1));
        pose.scale(16, 16, 16);
        boolean flat = !model.usesBlockLight();
        if (flat) {
            Lighting.setupForFlatItems();
        }
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.GUI, false, pose,
                type -> new Faded(buffers.getBuffer(translucent(type)), alpha), FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, model);
        buffers.endBatch();
        if (flat) {
            Lighting.setupFor3DItems();
        }
        pose.popPose();
    }

    private static RenderType translucent(RenderType type) {
        if (type == Sheets.cutoutBlockSheet() || type == Sheets.solidBlockSheet()) {
            return Sheets.translucentCullBlockSheet();
        }
        return type;
    }

    @MethodsReturnNonnullByDefault
    private record Faded(VertexConsumer inner, float alpha) implements VertexConsumer {

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            inner.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alphaValue) {
            inner.color(red, green, blue, (int) (alphaValue * alpha));
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            inner.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            inner.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            inner.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            inner.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            inner.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alphaValue) {
            inner.defaultColor(red, green, blue, (int) (alphaValue * alpha));
        }

        @Override
        public void unsetDefaultColor() {
            inner.unsetDefaultColor();
        }
    }
}
