package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Finds what a player is looking at through the scanner. The same on both sides: the server scans
 * it, and the client shows its aspects.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanTargeting {

    public static final double RANGE = 8;

    /**
     * What the player is looking at.
     *
     * @param targets what scanning it scans: one target, or a dropped item's item and parts
     * @param name    what to call it
     */
    public record Looked(List<ScanTarget> targets, Component name) {}

    public static @Nullable Looked lookedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        BlockHitResult block = player.level().clip(new ClipContext(eye, eye.add(look.scale(RANGE)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        double reach = block.getType() == HitResult.Type.MISS ? RANGE : block.getLocation().distanceTo(eye);
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look.scale(reach)), box,
                e -> !e.isSpectator() && (e.isPickable() || e instanceof ItemEntity), reach * reach);
        if (entity != null) {
            Entity hit = entity.getEntity();
            Component name = hit instanceof ItemEntity item ? item.getItem().getHoverName() : hit.getDisplayName();
            return new Looked(ScanTargets.of(hit), name);
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            BlockState state = player.level().getBlockState(block.getBlockPos());
            if (!state.isAir()) {
                return new Looked(List.of(ScanTarget.of(state)), state.getBlock().getName());
            }
        }
        return null;
    }
}
