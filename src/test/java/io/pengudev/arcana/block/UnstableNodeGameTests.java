package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.entity.AspectOrb;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.behaviour.HungryNode;
import io.pengudev.arcana.common.node.behaviour.UnstableNode;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaEntities;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.Objects;
import java.util.UUID;

/** Unstable nodes shifting and dropping aspect orbs, and the orbs themselves. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnstableNodeGameTests {

    private static final BlockPos NODE = new BlockPos(1, 2, 1);
    private static final float EPSILON = 1.0E-3F;

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static void checkClose(GameTestHelper helper, float expected, float actual, String what) {
        check(helper, Math.abs(expected - actual) < EPSILON, what + ": expected " + expected + ", got " + actual);
    }

    private static AuraNode place(GameTestHelper helper, AspectStack... aspects) {
        // Fading, so regeneration doesn't change the numbers.
        AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                ArcanaNodeTypes.UNSTABLE, NodeModifier.FADING, AspectList.of(aspects));
        if (node == null) {
            throw new IllegalStateException("Couldn't place a node");
        }
        return node;
    }

    /**
     * Removes the node and any orbs, then passes the test. The template is a single block, so the node is outside
     * it and would otherwise outlive the test, shifting and dropping orbs, or for a hungry node, eating.
     */
    private static void finish(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(NODE);
        helper.getLevel().removeBlock(pos, false);
        helper.getLevel().getEntities((Entity) null, new AABB(pos).inflate(14), entity -> entity instanceof AspectOrb)
                .forEach(Entity::discard);
        helper.succeed();
    }

    private static VisConfig config() {
        return ConfigModules.get(VisConfig.class);
    }

    private static AspectOrb orb(GameTestHelper helper, Aspect aspect, float amount) {
        AspectOrb orb = AspectOrb.create(helper.getLevel(), Vec3.atCenterOf(helper.absolutePos(NODE)), aspect,
                amount);
        // Past the pickup delay.
        orb.tickCount = 20;
        return orb;
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_orb_test"));
    }

    /** A greatwood wand with gold caps: 50 of each primal. */
    private static ItemStack wand() {
        return ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
    }

    private static float vis(ItemStack device, Aspect aspect) {
        return device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow().getVis(aspect);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void shiftsStayInBounds(GameTestHelper helper) {
        AuraNode node = place(helper, new AspectStack(ArcanaAspects.FIRE, 20), new AspectStack(ArcanaAspects.WATER, 3));
        RandomSource random = RandomSource.create(42);
        boolean visChanged = false;
        boolean maxChanged = false;
        for (int i = 0; i < 200; i++) {
            float fireBefore = node.getVis(ArcanaAspects.FIRE);
            int maxBefore = node.getMaxVis(ArcanaAspects.FIRE);
            UnstableNode.shift(node, random, config());
            for (Aspect aspect : node.getAspects()) {
                float vis = node.getVis(aspect);
                int max = node.getMaxVis(aspect);
                check(helper, max >= 1 && max <= config().maxGrownAspect, aspect + " max out of bounds: " + max);
                check(helper, vis >= 0 && vis <= max, aspect + " vis out of bounds: " + vis + "/" + max);
            }
            visChanged |= node.getVis(ArcanaAspects.FIRE) != fireBefore;
            maxChanged |= node.getMaxVis(ArcanaAspects.FIRE) != maxBefore;
        }
        checkEquals(helper, 2, node.getAspects().size(), "shifting keeps every aspect");
        check(helper, visChanged, "vis shifted");
        check(helper, maxChanged, "the maximum shifted");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void droppingAnOrbCostsTheNodeVis(GameTestHelper helper) {
        AuraNode node = place(helper, new AspectStack(ArcanaAspects.FIRE, 10));
        AspectOrb orb = UnstableNode.dropOrb(helper.getLevel(), helper.absolutePos(NODE), node,
                helper.getLevel().random, config());
        check(helper, orb != null, "an orb was dropped");
        checkEquals(helper, ArcanaAspects.FIRE, orb.getAspect(), "orb aspect");
        checkClose(helper, (float) config().unstableOrbVis, orb.getAmount(), "orb vis");
        checkClose(helper, 10 - (float) config().unstableOrbVis, node.getVis(ArcanaAspects.FIRE), "node vis");
        checkEquals(helper, 10, node.getMaxVis(ArcanaAspects.FIRE), "the node isn't harmed");
        orb.discard();
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void orbsNeverTakeTheLastVisOrCompounds(GameTestHelper helper) {
        AuraNode node = place(helper, new AspectStack(ArcanaAspects.FIRE, 2), new AspectStack(ArcanaAspects.METAL, 20));
        AspectOrb orb = UnstableNode.dropOrb(helper.getLevel(), helper.absolutePos(NODE), node,
                helper.getLevel().random, config());
        check(helper, orb != null, "an orb was dropped");
        checkEquals(helper, ArcanaAspects.FIRE, orb.getAspect(), "only primals drop as orbs");
        checkClose(helper, 1, orb.getAmount(), "orb vis, leaving 1");
        checkClose(helper, 1, node.getVis(ArcanaAspects.FIRE), "node vis");
        orb.discard();
        check(helper, UnstableNode.dropOrb(helper.getLevel(), helper.absolutePos(NODE), node,
                helper.getLevel().random, config()) == null, "no orb once only the last vis is left");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void orbsFillTheHeldDeviceFirst(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack held = wand();
        ItemStack carried = wand();
        player.getInventory().selected = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.getInventory().items.set(5, carried);

        AspectOrb small = orb(helper, ArcanaAspects.FIRE, 3);
        small.playerTouch(player);
        check(helper, small.isRemoved(), "a used-up orb is gone");
        checkClose(helper, 3, vis(held, ArcanaAspects.FIRE), "held wand");
        checkClose(helper, 0, vis(carried, ArcanaAspects.FIRE), "carried wand");

        AspectOrb big = orb(helper, ArcanaAspects.FIRE, 60);
        big.playerTouch(player);
        check(helper, big.isRemoved(), "the big orb fit");
        checkClose(helper, 50, vis(held, ArcanaAspects.FIRE), "held wand, full");
        checkClose(helper, 13, vis(carried, ArcanaAspects.FIRE), "carried wand gets the rest");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void orbsStayWithoutRoom(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        AspectOrb orb = orb(helper, ArcanaAspects.FIRE, 3);
        orb.playerTouch(player);
        check(helper, !orb.isRemoved(), "the orb stays with no device to fill");
        checkClose(helper, 3, orb.getAmount(), "orb vis");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void orbsOfTheSameAspectClump(GameTestHelper helper) {
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(NODE));
        AspectOrb first = AspectOrb.create(helper.getLevel(), centre, ArcanaAspects.FIRE, 2);
        AspectOrb second = AspectOrb.create(helper.getLevel(), centre.add(0.6, 0, 0), ArcanaAspects.FIRE, 3);
        AspectOrb water = AspectOrb.create(helper.getLevel(), centre.add(0, 0, 0.3), ArcanaAspects.WATER, 4);
        AspectOrb far = AspectOrb.create(helper.getLevel(), centre.add(5, 0, 0), ArcanaAspects.FIRE, 1);
        for (AspectOrb orb : new AspectOrb[] { first, second, water, far }) {
            orb.setNoGravity(true);
            orb.setDeltaMovement(Vec3.ZERO);
            helper.getLevel().addFreshEntity(orb);
        }
        checkEquals(helper, 1, first.mergeNearby(), "orbs taken in");
        checkClose(helper, 5, first.getAmount(), "clumped vis");
        check(helper, second.isRemoved(), "the near fire orb was taken in");
        check(helper, !water.isRemoved(), "a different aspect stays apart");
        check(helper, !far.isRemoved(), "a far orb stays apart");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void orbsSaveAndLoad(GameTestHelper helper) {
        AspectOrb orb = orb(helper, ArcanaAspects.WATER, 2.5F);
        CompoundTag tag = orb.saveWithoutId(new CompoundTag());
        AspectOrb loaded = new AspectOrb(ArcanaEntities.ASPECT_ORB.get(), helper.getLevel());
        loaded.load(tag);
        checkEquals(helper, ArcanaAspects.WATER, loaded.getAspect(), "aspect");
        checkClose(helper, 2.5F, loaded.getAmount(), "vis");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "hungry_node_eatsOrbs")
    public static void hungryNodesEatOrbs(GameTestHelper helper) {
        AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                ArcanaNodeTypes.HUNGRY, NodeModifier.FADING, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 5)));
        AspectOrb orb = orb(helper, ArcanaAspects.WATER, 3);
        orb.setNoGravity(true);
        helper.getLevel().addFreshEntity(orb);
        HungryNode.INSTANCE.tick(helper.getLevel(), helper.absolutePos(NODE), node);
        check(helper, orb.isRemoved(), "the orb was eaten");
        checkEquals(helper, 1, node.getMaxVis(ArcanaAspects.WATER), "1 point of the orb's aspect");
        finish(helper);
    }
}
