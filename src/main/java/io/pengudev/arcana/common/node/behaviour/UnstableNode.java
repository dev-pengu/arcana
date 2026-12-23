package io.pengudev.arcana.common.node.behaviour;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.entity.AspectOrb;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.wand.DeviceVisHandler;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Unstable node behaviour.
 *
 * <ul>
 *   <li>Roughly {@code unstableShiftSeconds}, the node shifts by causing each aspect to move up or down
 *   by up to {@code unstableVisShift} of its maximum, and with a chance of {@code unstableMaxShiftChance}
 *   its maximum moves by up to {@code unstableMaxShift} of itself.</li>
 *   <li>Roughly {@code unstableOrbSeconds}, it drops an {@link AspectOrb} of one of its primal aspects,
 *   holding {@code unstableOrbVis}, at the cost of its own vis.</li>
 * </ul>
 */
// TODO Unstable nodes are drawn with the normal node's texture; give them a distinctive particle around the core
// once one is designed.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UnstableNode implements NodeBehaviour {

    public static final UnstableNode INSTANCE = new UnstableNode();

    private static final double ORB_OFFSET = 0.25;

    @Override
    public void tick(ServerLevel level, BlockPos pos, AuraNode node) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        RandomSource random = level.random;
        if (random.nextDouble() < 1 / (config.unstableShiftSeconds * 20)) {
            shift(node, random, config);
        }
        if (config.unstableOrbSeconds > 0 && random.nextDouble() < 1 / (config.unstableOrbSeconds * 20)) {
            dropOrb(level, pos, node, random, config);
        }
    }

    public static void shift(AuraNode node, RandomSource random, VisConfig config) {
        for (Aspect aspect : node.getAspects()) {
            int max = node.getMaxVis(aspect);
            if (random.nextDouble() < config.unstableMaxShiftChance) {
                int change = Math.max(1, Mth.ceil(max * config.unstableMaxShift));
                max = Mth.clamp(max + random.nextIntBetweenInclusive(-change, change), 1,
                        Math.max(max, config.maxGrownAspect));
            }
            float range = (float) (max * config.unstableVisShift);
            float vis = node.getVis(aspect) + (random.nextFloat() * 2 - 1) * range;
            node.set(aspect, Mth.clamp(vis, 0, max), max);
        }
    }

    public static @Nullable AspectOrb dropOrb(ServerLevel level, BlockPos pos, AuraNode node, RandomSource random,
                                              VisConfig config) {
        List<Aspect> spare = new ArrayList<>();
        for (Aspect aspect : node.getAspects()) {
            if (DeviceVisHandler.isPrimal(aspect) && node.getVis(aspect) > 1) {
                spare.add(aspect);
            }
        }
        if (spare.isEmpty()) {
            return null;
        }
        Aspect aspect = spare.get(random.nextInt(spare.size()));
        float amount = Math.min((float) config.unstableOrbVis, node.getVis(aspect) - 1);
        float taken = node.drain(aspect, amount, false);
        if (taken <= 0) {
            return null;
        }
        AspectOrb orb = AspectOrb.create(level, Vec3.atCenterOf(pos).add(0, ORB_OFFSET, 0), aspect, taken);
        level.addFreshEntity(orb);
        return orb;
    }
}
