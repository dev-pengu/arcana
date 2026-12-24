package io.pengudev.arcana.integration.curios;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.render.MonocleRenderer;
import io.pengudev.arcana.common.item.GogglesItem;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaCurioRenderers {

    public static void register() {
        CuriosRendererRegistry.register(ArcanaItems.GOGGLES_OF_REVEALING.get(), Goggles::new);
        CuriosRendererRegistry.register(ArcanaItems.RESEARCH_MONOCLE.get(), Monocle::new);
    }

    private static final class Goggles implements ICurioRenderer {

        private static final ResourceLocation TEXTURE = Constants.parseResource(GogglesItem.WORN_TEXTURE);

        private final HumanoidModel<LivingEntity> model = new HumanoidModel<>(
                Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack,
                                                                              SlotContext slotContext,
                                                                              PoseStack pose,
                                                                              RenderLayerParent<T, M> parent,
                                                                              MultiBufferSource buffers, int light,
                                                                              float limbSwing, float limbSwingAmount,
                                                                              float partialTicks, float ageInTicks,
                                                                              float netHeadYaw, float headPitch) {
            if (!(parent.getModel() instanceof HumanoidModel<?> wearer)) {
                return;
            }
            model.head.copyFrom(wearer.head);
            model.head.visible = true;
            model.head.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(TEXTURE)), light,
                    OverlayTexture.NO_OVERLAY);
        }
    }

    private static final class Monocle implements ICurioRenderer {

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack,
                                                                              SlotContext slotContext,
                                                                              PoseStack pose,
                                                                              RenderLayerParent<T, M> parent,
                                                                              MultiBufferSource buffers, int light,
                                                                              float limbSwing, float limbSwingAmount,
                                                                              float partialTicks, float ageInTicks,
                                                                              float netHeadYaw, float headPitch) {
            if (parent.getModel() instanceof HumanoidModel<?> wearer) {
                MonocleRenderer.renderLens(pose, wearer.head,
                        buffers.getBuffer(RenderType.armorCutoutNoCull(MonocleRenderer.TEXTURE)), light,
                        OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }
}
