package io.pengudev.arcana.client.render;

import io.pengudev.arcana.common.item.ScannerItem;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import com.mojang.blaze3d.vertex.PoseStack;
import org.jetbrains.annotations.Nullable;

public final class ScannerClientExtensions implements IClientItemExtensions {

    public static final ScannerClientExtensions INSTANCE = new ScannerClientExtensions();

    private static final float RAISE_TICKS = 4;
    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;
    private static final float EQUIP_DROP = -0.6F;
    private static final float FACE_Y = -0.02F;
    private static final float FACE_Z = -0.36F;

    private ScannerClientExtensions() {}

    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return ScannerItem.isScanning(stack, entity) ? HumanoidModel.ArmPose.SPYGLASS : null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        if (!ScannerItem.isScanning(stack, player)) {
            return false;
        }
        float used = stack.getUseDuration() - player.getUseItemRemainingTicks() + partialTick;
        float raise = Mth.clamp(used / RAISE_TICKS, 0, 1);
        raise = raise * raise * (3 - 2 * raise);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(Mth.lerp(raise, side * HAND_X, 0),
                Mth.lerp(raise, HAND_Y + equipProcess * EQUIP_DROP, FACE_Y),
                Mth.lerp(raise, HAND_Z, FACE_Z));
        return true;
    }
}
