package io.pengudev.arcana.common.item;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.NodeSight;
import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Finds what a player is looking at through the scanner. The same on both sides: the server scans
 * it, and the client shows its aspects. An aura node counts if nothing else is nearer.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanTargeting {

    public static final double RANGE = 8;

    /**
     * What the player is looking at.
     *
     * @param targets     what scanning it scans: one target, or a dropped item's item and parts
     * @param name        what to call it
     * @param node        the aura node, if it is one
     * @param knownPoints the points of targets whose points don't come from aspect data: a node's come from the
     *                    node, and a scannable {@link io.pengudev.arcana.aspect.AspectCarrier}'s from its stack
     */
    public record Looked(List<ScanTarget> targets, Component name, @Nullable AuraNode node,
                         Map<ScanTarget, AspectList> knownPoints) {

        public Looked(List<ScanTarget> targets, Component name) {
            this(targets, name, null, Map.of());
        }

        public AspectList points() {
            AspectList points = AspectList.EMPTY;
            for (ScanTarget target : targets) {
                points = points.add(ScanTargets.points(target, knownPoints));
            }
            return points;
        }
    }

    public static AspectList nodePoints(AuraNode node) {
        List<AspectStack> points = new ArrayList<>();
        for (Aspect aspect : node.getAspects()) {
            points.add(new AspectStack(aspect, ScanAPI.NODE_ASPECT_POINTS));
        }
        return AspectList.of(points);
    }

    public static Component nodeName(AuraNode node) {
        Component type = Component.translatable(node.getNodeType().translationKey());
        return node.getModifier() == NodeModifier.NORMAL ? ScannerText.NODE_NAME.get(type) :
                ScannerText.NODE_NAME_MODIFIED.get(Component.translatable(node.getModifier().translationKey()), type);
    }

    public static @Nullable Looked lookedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        BlockHitResult block = player.level().clip(new ClipContext(eye, eye.add(look.scale(RANGE)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        double reach = block.getType() == HitResult.Type.MISS ? RANGE : block.getLocation().distanceTo(eye);
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look.scale(reach)), box,
                e -> !e.isSpectator() && (e.isPickable() || e instanceof ItemEntity), reach * reach);
        AuraNodeBlockEntity node = NodeSight.lookedAt(player, RANGE);
        if (node != null && (entity == null ||
                Vec3.atCenterOf(node.getBlockPos()).distanceToSqr(eye) < entity.getLocation().distanceToSqr(eye))) {
            ScanTarget target = ScanTarget.ofNode(node.getId());
            return new Looked(List.of(target), nodeName(node), node, Map.of(target, nodePoints(node)));
        }
        if (entity != null) {
            Entity hit = entity.getEntity();
            List<ScanTarget> targets = ScanTargets.of(hit);
            if (targets.isEmpty()) {
                // Something that can't be scanned
                return null;
            }
            if (hit instanceof ItemEntity item) {
                return new Looked(targets, item.getItem().getHoverName(), null,
                        ScanTargets.knownPoints(item.getItem()));
            }
            return new Looked(targets, hit.getDisplayName());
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
