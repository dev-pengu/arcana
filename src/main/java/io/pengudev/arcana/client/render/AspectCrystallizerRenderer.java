package io.pengudev.arcana.client.render;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.AspectCrystallizerBlock;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/**
 * Draws the aspect crystallizer's essentia in its glass tower, as high as it is full, and the item on its pedestal,
 * small enough to turn between the gold posts without touching them.
 */
public class AspectCrystallizerRenderer implements BlockEntityRenderer<AspectCrystallizerBlockEntity> {

    private static final float ITEM_SCALE = 0.25F;
    private static final float DEGREES_PER_TICK = 2;
    private static final float BOB = 0.5F / 16;
    private static final float BOB_SPEED = 0.08F;

    private final ItemRenderer items;

    public AspectCrystallizerRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(AspectCrystallizerBlockEntity crystallizer, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        Direction facing = crystallizer.getBlockState().getValue(AspectCrystallizerBlock.FACING);
        renderItem(crystallizer, facing, partialTick, pose, buffers, light, overlay);
        float fill = crystallizer.shownFill(partialTick);
        Aspect aspect = crystallizer.getAspect();
        if (fill <= 0.001F || aspect == Aspect.EMPTY) {
            return;
        }
        AABB inside = AspectCrystallizerBlock.turned(AspectCrystallizerBlock.TOWER_INSIDE, facing);
        EssentiaFluid.render(aspect, fill, pose, buffers, light, (float) inside.minX, (float) inside.minZ,
                (float) inside.maxX, (float) inside.maxZ, (float) inside.minY, (float) (inside.maxY - inside.minY));
    }

    private void renderItem(AspectCrystallizerBlockEntity crystallizer, Direction facing, float partialTick,
                            PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = crystallizer.getItem();
        Level level = crystallizer.getLevel();
        if (stack.isEmpty() || level == null) {
            return;
        }
        float time = level.getGameTime() + partialTick;
        AABB spot = AspectCrystallizerBlock.turned(AspectCrystallizerBlock.ITEM_SPOT, facing);
        pose.pushPose();
        pose.translate(spot.minX, spot.minY + Mth.sin(time * BOB_SPEED) * BOB, spot.minZ);
        pose.mulPose(Axis.YP.rotationDegrees(time * DEGREES_PER_TICK % 360));
        pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level,
                (int) crystallizer.getBlockPos().asLong());
        pose.popPose();
    }
}
