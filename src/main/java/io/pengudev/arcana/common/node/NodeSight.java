package io.pengudev.arcana.common.node;

import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.integration.ModIntegration;
import io.pengudev.arcana.integration.curios.CuriosCompat;
import io.pengudev.arcana.node.NodeRevealer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Seeing and targeting aura nodes. Without help a node is only a faint shimmer. A player holding a scanner
 * sees it whole. Nodes have no block shape, so the usual crosshair target never finds them; {@link #lookedAt}
 * finds the node a player is looking at instead, the same on both sides.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeSight {

    /** How close the look line has to pass to a node's centre to target it. */
    public static final double TARGET_RADIUS = 0.5;
    private static final double STEP = 0.1;

    public static boolean canSeeNodes(@Nullable Player player) {
        return player != null && (player.getMainHandItem().getItem() instanceof ScannerItem ||
                player.getOffhandItem().getItem() instanceof ScannerItem || wearsRevealer(player));
    }

    public static boolean wearsRevealer(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof NodeRevealer) {
            return true;
        }
        return ModIntegration.CURIOS
                .callIfEnabled(() -> CuriosCompat.isEquipped(entity, stack -> stack.getItem() instanceof NodeRevealer))
                .orElse(false);
    }

    public static @Nullable AuraNodeBlockEntity lookedAt(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(eye);
        Set<BlockPos> checked = new HashSet<>();
        for (double distance = 0; distance <= reach + TARGET_RADIUS; distance += STEP) {
            BlockPos pos = BlockPos.containing(eye.add(look.scale(distance)));
            if (!checked.add(pos) || !(level.getBlockEntity(pos) instanceof AuraNodeBlockEntity node)) {
                continue;
            }
            Vec3 toCentre = Vec3.atCenterOf(pos).subtract(eye);
            double along = toCentre.dot(look);
            if (along > 0 && along <= reach + TARGET_RADIUS &&
                    toCentre.subtract(look.scale(along)).lengthSqr() <= TARGET_RADIUS * TARGET_RADIUS) {
                return node;
            }
        }
        return null;
    }
}
