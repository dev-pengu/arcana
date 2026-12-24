package io.pengudev.arcana.client.render;

import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;

/**
 * The waving of a casting device drawing vis from a node: the device is raised and pointed at the node, and
 * its tip circles while the vis flows. In first person the held item moves; in third person the arm is held
 * out along the player's gaze, as when aiming a bow, and circles.
 */
public final class CastingDeviceClientExtensions implements IClientItemExtensions {

    public static final CastingDeviceClientExtensions INSTANCE = new CastingDeviceClientExtensions();

    private static final float RAISE_TICKS = 5;
    private static final float CIRCLE_SPEED = 0.35F;

    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;
    private static final float EQUIP_DROP = -0.6F;
    private static final float RAISED_X = 0.36F;
    private static final float RAISED_Y = -0.42F;
    private static final float TIP_POINT_DEGREES = 50;
    private static final float TURN_IN_DEGREES = 8;
    private static final float CIRCLE_RADIUS = 0.05F;
    private static final float CIRCLE_TILT_DEGREES = 6;

    private static final float THIRD_PERSON_ARM_CIRCLE_RADIANS = 0.14F;

    private static final HumanoidModel.ArmPose DRAWING_POSE = HumanoidModel.ArmPose.create("ARCANA_DRAWING_VIS",
            false, CastingDeviceClientExtensions::poseArm);

    private CastingDeviceClientExtensions() {}

    private static boolean isDrawing(LivingEntity entity, InteractionHand hand) {
        return entity.isUsingItem() && entity.getUsedItemHand() == hand &&
                entity.getUseItem().getItem() instanceof MagicDevice;
    }

    private static float drawingTicks(LivingEntity entity, float partialTick) {
        return entity.getTicksUsingItem() + partialTick;
    }

    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return isDrawing(entity, hand) ? DRAWING_POSE : null;
    }

    private static void poseArm(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float ticks = drawingTicks(entity, Minecraft.getInstance().getFrameTime());
        float raise = smooth(ticks / RAISE_TICKS);
        float angle = ticks * CIRCLE_SPEED;
        float pointX = model.head.xRot - Mth.HALF_PI + Mth.sin(angle) * THIRD_PERSON_ARM_CIRCLE_RADIANS;
        float pointY = model.head.yRot - side * 0.1F + Mth.cos(angle) * THIRD_PERSON_ARM_CIRCLE_RADIANS;
        part.xRot = Mth.lerp(raise, part.xRot, pointX);
        part.yRot = Mth.lerp(raise, part.yRot, pointY);
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (!isDrawing(player, hand)) {
            return false;
        }
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float ticks = drawingTicks(player, partialTick);
        float raise = smooth(ticks / RAISE_TICKS);
        float angle = ticks * CIRCLE_SPEED;
        pose.translate(Mth.lerp(raise, HAND_X, RAISED_X) * side + Mth.cos(angle) * CIRCLE_RADIUS * raise,
                Mth.lerp(raise, HAND_Y + equipProcess * EQUIP_DROP, RAISED_Y) + Mth.sin(angle) * CIRCLE_RADIUS * raise,
                HAND_Z);
        pose.mulPose(Axis.YP.rotationDegrees(side * TURN_IN_DEGREES * raise));
        pose.mulPose(
                Axis.XP.rotationDegrees(-TIP_POINT_DEGREES * raise + Mth.sin(angle) * CIRCLE_TILT_DEGREES * raise));
        pose.mulPose(Axis.ZP.rotationDegrees(-side * Mth.cos(angle) * CIRCLE_TILT_DEGREES * raise));
        return true;
    }

    private static float smooth(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
