package io.pengudev.arcana.common.node.behaviour;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.entity.AspectOrb;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaDamageTypes;
import io.pengudev.arcana.common.wand.DeviceVisHandler;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What a hungry node does each tick, the {@link NodeBehaviour} of {@link ArcanaNodeTypes#HUNGRY}, as set in
 * {@link VisConfig}'s {@code hungry} options.
 * Behaviour of a hungry node.
 *
 * <ul>
 * <li>Suction comes in spurts: {@code hungryPullSeconds} of pull, then {@code hungryRestSeconds} of rest.</li>
 * <li>During suction, it pulls in living things, items, experience, projectiles, and falling blocks within
 * {@code hungryPullRadius}.</li>
 * <li>Pull strength grows the closer things get to the center of the node, up to {@code hungryLethalRadius}.</li>
 * <li>At the start of a spurt it flings players near it into the air.</li>
 * <li>At the start of each spurt it rips {@code hungryBlocksPerSpurt} blocks out of the landscape</li>
 * <li>Anything touching it is eaten, or damaged in the case of living things.</li>
 * <li>Each aspect orb it eats feeds it 1 point of the orb's aspect.</li>
 * <li>Each item stack it eats feeds it 1 point of one of the stack's primal aspects raising its maximum.</li>
 * </ul>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class HungryNode implements NodeBehaviour {

    public static final HungryNode INSTANCE = new HungryNode();

    public static final TagKey<net.minecraft.world.level.block.Block> IMMUNE = TagKey.create(Registries.BLOCK,
            Constants.resource("hungry_node_immune"));

    private static final double CORE_RADIUS = 0.6;
    private static final float MAX_BLOCK_HARDNESS = 5;
    private static final double LIGHT_PULL = 0.01;
    private static final double STRONG_PULL = 0.25;
    private static final double LETHAL_SPEED = 0.5;
    private static final double MAX_SPEED = 1.5;
    private static final int RIP_TRIES = 8;
    private static final double RIP_STEP = 0.5;

    @Override
    public void tick(ServerLevel level, BlockPos pos, AuraNode node) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        if (!config.hungryEnabled) {
            return;
        }
        Vec3 centre = Vec3.atCenterOf(pos);
        long phase = spurtPhase(level, node, config);
        if (phase >= 0) {
            if (phase == 0) {
                for (int i = 0; i < config.hungryBlocksPerSpurt; i++) {
                    ripBlock(level, pos, config);
                }
            }
            pull(level, centre, config, phase == 0);
        }
        eat(level, node, centre, config);
    }

    public static long spurtPhase(ServerLevel level, AuraNode node, VisConfig config) {
        int pullTicks = Math.max(1, (int) Math.round(config.hungryPullSeconds * 20));
        int cycle = pullTicks + Math.max(0, (int) Math.round(config.hungryRestSeconds * 20));
        long tick = Math.floorMod(level.getGameTime() + node.getId().hashCode(), cycle);
        return tick < pullTicks ? tick : -1;
    }

    // -----------------------------------------------------------------
    // Pulling
    // -----------------------------------------------------------------

    private static void pull(ServerLevel level, Vec3 centre, VisConfig config, boolean fling) {
        double radius = config.hungryPullRadius;
        double lethal = Math.min(config.hungryLethalRadius, radius);
        for (Entity entity : level.getEntities((Entity) null, new AABB(centre, centre).inflate(radius),
                HungryNode::pulled)) {
            Vec3 toNode = centre.subtract(entity.getBoundingBox().getCenter());
            double distance = toNode.length();
            if (distance > radius || distance < 1.0E-3) {
                continue;
            }
            Vec3 direction = toNode.scale(1 / distance);
            double closeness = radius <= lethal ? 1 : Mth.clamp((radius - distance) / (radius - lethal), 0, 1);
            Vec3 motion = entity.getDeltaMovement();
            if (distance <= lethal) {
                motion = direction.scale(Math.min(distance, Math.max(LETHAL_SPEED, motion.dot(direction))));
            } else {
                motion = motion.add(direction.scale(Mth.lerp(closeness * closeness, LIGHT_PULL, STRONG_PULL)));
            }
            if (fling && entity instanceof Player && config.hungryFlingStrength > 0) {
                motion = motion.add(0, config.hungryFlingStrength * (0.3 + 0.7 * closeness), 0);
            }
            if (motion.length() > MAX_SPEED) {
                motion = motion.normalize().scale(MAX_SPEED);
            }
            entity.setDeltaMovement(motion);
            entity.hasImpulse = true;
            entity.hurtMarked = true;
            entity.resetFallDistance();
            if (motion.y > 0 && !(entity instanceof Player)) {
                entity.setOnGround(false);
            }
        }
    }

    /** Whether a hungry node pulls on and eats the entity. */
    public static boolean pulled(Entity entity) {
        if (!entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative();
        }
        return entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof ExperienceOrb ||
                entity instanceof AspectOrb ||
                entity instanceof Projectile || entity instanceof FallingBlockEntity;
    }

    // -----------------------------------------------------------------
    // Eating
    // -----------------------------------------------------------------

    private static void eat(ServerLevel level, AuraNode node, Vec3 centre, VisConfig config) {
        boolean hurtTick = level.getGameTime() % 10 == 0;
        for (Entity entity : level.getEntities((Entity) null, new AABB(centre, centre).inflate(CORE_RADIUS),
                HungryNode::pulled)) {
            if (entity instanceof LivingEntity living) {
                if (hurtTick && config.hungryDamagePerSecond > 0) {
                    living.hurt(ArcanaDamageTypes.source(level, ArcanaDamageTypes.HUNGRY_NODE),
                            (float) (config.hungryDamagePerSecond / 2));
                }
            } else {
                if (entity instanceof ItemEntity item) {
                    feed(node, item.getItem(), level.random, config);
                } else if (entity instanceof AspectOrb orb && orb.getAspect() != null &&
                        DeviceVisHandler.isPrimal(orb.getAspect())) {
                            node.grow(orb.getAspect(), 1, config.maxGrownAspect);
                        }
                entity.discard();
            }
        }
    }

    public static @Nullable Aspect feed(AuraNode node, ItemStack stack, RandomSource random,
                                        VisConfig config) {
        List<AspectStack> primals = new ArrayList<>();
        float total = 0;
        for (AspectStack aspect : ArcanaAPI.get().aspect().getAspectsForStack(stack)) {
            if (aspect.getAmount() > 0 && DeviceVisHandler.isPrimal(aspect.getAspect())) {
                primals.add(aspect);
                total += aspect.getAmount();
            }
        }
        if (primals.isEmpty()) {
            return null;
        }
        float roll = random.nextFloat() * total;
        Aspect picked = primals.get(primals.size() - 1).getAspect();
        for (AspectStack aspect : primals) {
            roll -= aspect.getAmount();
            if (roll < 0) {
                picked = aspect.getAspect();
                break;
            }
        }
        node.grow(picked, 1, config.maxGrownAspect);
        return picked;
    }

    // -----------------------------------------------------------------
    // Ripping out blocks
    // -----------------------------------------------------------------

    private static void ripBlock(ServerLevel level, BlockPos pos, VisConfig config) {
        for (int i = 0; i < RIP_TRIES; i++) {
            BlockPos target = findBlock(level, pos, config.hungryBlockRadius, level.random);
            if (target != null && canRip(level, target, config)) {
                rip(level, target);
                return;
            }
        }
    }

    private static @Nullable BlockPos findBlock(ServerLevel level, BlockPos origin, double radius,
                                                RandomSource random) {
        Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        if (direction.lengthSqr() < 1.0E-6) {
            return null;
        }
        direction = direction.normalize();
        Vec3 centre = Vec3.atCenterOf(origin);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double step = RIP_STEP; step <= radius; step += RIP_STEP) {
            pos.set(BlockPos.containing(centre.add(direction.scale(step))));
            if (pos.equals(origin)) {
                continue;
            }
            if (!level.isLoaded(pos)) {
                return null;
            }
            if (!level.getBlockState(pos).isAir()) {
                return pos.immutable();
            }
        }
        return null;
    }

    public static boolean canRip(ServerLevel level, BlockPos pos, VisConfig config) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity() || state.is(IMMUNE)) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness >= MAX_BLOCK_HARDNESS || state.getBlock().asItem() == Items.AIR) {
            return false;
        }
        return !blacklisted(state, config);
    }

    private static boolean blacklisted(BlockState state, VisConfig config) {
        for (String entry : config.hungryBlockBlacklist) {
            String trimmed = entry.trim();
            if (trimmed.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(trimmed.substring(1));
                if (tag != null && state.is(TagKey.create(Registries.BLOCK, tag))) {
                    return true;
                }
            } else {
                ResourceLocation id = ResourceLocation.tryParse(trimmed);
                if (id != null && id.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void rip(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new ItemStack(state.getBlock().asItem()));
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }
}
