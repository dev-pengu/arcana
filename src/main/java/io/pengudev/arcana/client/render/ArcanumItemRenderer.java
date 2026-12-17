package io.pengudev.arcana.client.render;

import io.pengudev.arcana.client.animation.ArcanumAnimations;
import io.pengudev.arcana.client.model.ArcanumModel;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Draws the 3D arcanum when it is held or worn. The item model sends every other view (inventory,
 * ground, item frame) to the flat sprite instead, so this only runs for hands and head.
 *
 * <p>
 * Closed, the book shows its front cover, like the sprite. Opening, it turns a quarter turn about
 * the spine as the covers part (a little less in first person, to angle the pages at the player), so the open pages end
 * up facing where the cover did: the back
 * cover stays roughly in place while the front cover swings round.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcanumItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final float FIRST_PERSON_OPEN_TURN = 65.0F * Mth.DEG_TO_RAD;

    private static @Nullable ArcanumItemRenderer instance;

    private @Nullable ArcanumModel model;

    private ArcanumItemRenderer(Minecraft mc) {
        super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
    }

    /** The renderer, made the first time it is needed, once the game's renderers exist. */
    public static ArcanumItemRenderer get() {
        if (instance == null) {
            instance = new ArcanumItemRenderer(Minecraft.getInstance());
        }
        return instance;
    }

    /** Rebakes the model on the next draw, after resource packs change. */
    public static void modelsReloaded() {
        if (instance != null) {
            instance.model = null;
        }
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        model = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        if (model == null) {
            model = new ArcanumModel(mc.getEntityModels().bakeLayer(ArcanumModel.LAYER));
        }
        float partialTick = mc.getFrameTime();
        float progress = ArcanumAnimations.openAmount(stack, context, partialTick);
        float open = progress * progress * (3.0F - 2.0F * progress); // ease in and out
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + partialTick;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float turn = context.firstPerson() ? FIRST_PERSON_OPEN_TURN : Mth.HALF_PI;
        poseStack.mulPose(Axis.YP.rotation(-turn * open));
        poseStack.translate(-4.5F / 16.0F * (1.0F - open), 0.0F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(Mth.PI));
        model.setupAnim(open, time);
        model.renderToBuffer(poseStack,
                ItemRenderer.getFoilBufferDirect(buffers, model.renderType(ArcanumModel.TEXTURE), false,
                        stack.hasFoil()),
                packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }
}
