package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.behaviour.HungryNode;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Hungry nodes: pulling, eating, growing and ripping out blocks. Each test is its own batch, so the tests run one
 * after another: a hungry node would otherwise pull in items and rip out blocks from the tests around it.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class HungryNodeGameTests {

    private static final BlockPos NODE = new BlockPos(1, 4, 1);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    /** How far around the node to clear, past the reach of a hungry node's pull. */
    private static final int CLEAR_RADIUS = 14;

    /**
     * Removes aura nodes, items and experience around the test. The test template is a single block, so the
     * nodes these tests place are outside it and outlive the test: a hungry node left behind would go on eating
     * other tests' items, and leftover items can merge with a new test's.
     */
    private static void clear(GameTestHelper helper) {
        BlockPos centre = helper.absolutePos(NODE);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-CLEAR_RADIUS, -CLEAR_RADIUS, -CLEAR_RADIUS),
                centre.offset(CLEAR_RADIUS, CLEAR_RADIUS, CLEAR_RADIUS))) {
            if (helper.getLevel().getBlockState(pos).is(ArcanaBlocks.AURA_NODE.get())) {
                helper.getLevel().removeBlock(pos, false);
            }
        }
        AABB area = new AABB(centre).inflate(CLEAR_RADIUS);
        helper.getLevel().getEntities((Entity) null, area,
                entity -> entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof Pig)
                .forEach(Entity::discard);
    }

    /** Cleans up and passes the test. */
    private static void finish(GameTestHelper helper) {
        clear(helper);
        helper.succeed();
    }

    private static AuraNodeBlockEntity place(GameTestHelper helper, NodeType type, AspectStack... aspects) {
        clear(helper);
        ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE), type, NodeModifier.FADING,
                AspectList.of(aspects));
        if (!(helper.getBlockEntity(NODE) instanceof AuraNodeBlockEntity node)) {
            throw new IllegalStateException("Couldn't place a node");
        }
        return node;
    }

    /** Runs the test with the hungry config changed, putting it back after. */
    private static void withConfig(Consumer<VisConfig> change, Runnable test) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        boolean enabled = config.hungryEnabled;
        int blocks = config.hungryBlocksPerSpurt;
        String[] blacklist = config.hungryBlockBlacklist;
        int maxAspect = config.maxGrownAspect;
        try {
            change.accept(config);
            test.run();
        } finally {
            config.hungryEnabled = enabled;
            config.hungryBlocksPerSpurt = blocks;
            config.hungryBlockBlacklist = blacklist;
            config.maxGrownAspect = maxAspect;
        }
    }

    private static ItemEntity dropAtNode(GameTestHelper helper, ItemStack stack) {
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(NODE));
        ItemEntity item = new ItemEntity(helper.getLevel(), centre.x, centre.y - 0.2, centre.z, stack);
        item.setDeltaMovement(Vec3.ZERO);
        item.setNoGravity(true);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    @GameTest(template = "empty", timeoutTicks = 40, batch = "hungry_node_eatingAnItemGrowsAPrimal")
    public static void eatingAnItemGrowsAPrimal(GameTestHelper helper) {
        AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        ItemEntity dirt = dropAtNode(helper, new ItemStack(Items.DIRT, 16));
        helper.succeedWhen(() -> {
            check(helper, dirt.isRemoved(), "the dirt is eaten");
            // A whole stack is worth 1 point, of earth, which the node didn't have.
            checkEquals(helper, 1, node.getMaxVis(ArcanaAspects.EARTH), "earth max");
            checkEquals(helper, 5, node.getMaxVis(ArcanaAspects.FIRE), "fire max");
            clear(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40, batch = "hungry_node_eatingAnEssenceFeedsItsPrimal")
    public static void eatingAnEssenceFeedsItsPrimal(GameTestHelper helper) {
        AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        ItemEntity essence = dropAtNode(helper, ArcanaItems.ESSENCE.get().of(ArcanaAspects.WATER));
        helper.succeedWhen(() -> {
            check(helper, essence.isRemoved(), "the essence is eaten");
            // Its primal, water, feeds the node; its aura, a compound, doesn't.
            checkEquals(helper, 1, node.getMaxVis(ArcanaAspects.WATER), "water max");
            checkEquals(helper, 0, node.getMaxVis(ArcanaAspects.AURA), "aura max");
            clear(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40, batch = "hungry_node_eatingACompoundOnlyItemFeedsNothing")
    public static void eatingACompoundOnlyItemFeedsNothing(GameTestHelper helper) {
        AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        ItemEntity iron = dropAtNode(helper, new ItemStack(Items.IRON_INGOT));
        helper.succeedWhen(() -> {
            check(helper, iron.isRemoved(), "the iron is eaten");
            checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 5)), node.getMaxVis(),
                    "the node is unchanged");
            clear(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "hungry_node_growthRaisesTheMaxUpToTheCap")
    public static void growthRaisesTheMaxUpToTheCap(GameTestHelper helper) {
        withConfig(config -> config.maxGrownAspect = 6, () -> {
            AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY,
                    new AspectStack(ArcanaAspects.EARTH, 5));
            VisConfig config = ConfigModules.get(VisConfig.class);
            for (int i = 0; i < 3; i++) {
                HungryNode.feed(node, new ItemStack(Items.DIRT), helper.getLevel().random, config);
            }
            checkEquals(helper, 6, node.getMaxVis(ArcanaAspects.EARTH), "earth max, capped");
            checkEquals(helper, 6F, node.getVis(ArcanaAspects.EARTH), "earth vis");
        });
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 40, batch = "hungry_node_normalNodesDoNotEat")
    public static void normalNodesDoNotEat(GameTestHelper helper) {
        place(helper, ArcanaNodeTypes.NORMAL, new AspectStack(ArcanaAspects.FIRE, 5));
        ItemEntity dirt = dropAtNode(helper, new ItemStack(Items.DIRT));
        helper.runAtTickTime(30, () -> {
            check(helper, !dirt.isRemoved(), "a normal node left the dirt alone");
            finish(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "hungry_node_disabledHungryNodesDoNotEat")
    public static void disabledHungryNodesDoNotEat(GameTestHelper helper) {
        AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        ItemEntity dirt = dropAtNode(helper, new ItemStack(Items.DIRT));
        // Ticked by hand, so the config change can't leak into other tests.
        withConfig(config -> config.hungryEnabled = false,
                () -> HungryNode.INSTANCE.tick(helper.getLevel(), helper.absolutePos(NODE), node));
        check(helper, !dirt.isRemoved(), "a disabled hungry node left the dirt alone");
        HungryNode.INSTANCE.tick(helper.getLevel(), helper.absolutePos(NODE), node);
        check(helper, dirt.isRemoved(), "an enabled hungry node ate the dirt");
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 60, batch = "hungry_node_livingThingsAreHurtOnContact")
    public static void livingThingsAreHurtOnContact(GameTestHelper helper) {
        place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, NODE.below());
        pig.setNoGravity(true);
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(NODE));
        pig.moveTo(centre.x, centre.y - 0.4, centre.z);
        float health = pig.getHealth();
        helper.succeedWhen(() -> {
            check(helper, pig.getHealth() < health, "the pig was hurt (it is at " + pig.position() + ", the node at " +
                    centre + ", removed: " + pig.isRemoved() + ", phase " + helper.getLevel().getGameTime() % 10 + ")");
            clear(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "hungry_node_whatCanBeRippedOut")
    public static void whatCanBeRippedOut(GameTestHelper helper) {
        withConfig(config -> config.hungryBlockBlacklist = new String[] { "minecraft:sand", "#minecraft:logs" },
                () -> {
                    VisConfig config = ConfigModules.get(VisConfig.class);
                    BlockPos pos = new BlockPos(0, 2, 0);
                    record Case(net.minecraft.world.level.block.Block block, boolean rippable) {}
                    for (Case test : new Case[] {
                            new Case(Blocks.DIRT, true),
                            new Case(Blocks.STONE, true),
                            new Case(Blocks.OBSIDIAN, false), // hardness 50
                            new Case(Blocks.BEDROCK, false), // unbreakable
                            new Case(Blocks.CHEST, false), // holds things
                            new Case(Blocks.WATER, false),
                            new Case(Blocks.SAND, false), // blacklisted by id
                            new Case(Blocks.OAK_LOG, false), // blacklisted by tag
                    }) {
                        helper.setBlock(pos, test.block());
                        checkEquals(helper, test.rippable(),
                                HungryNode.canRip(helper.getLevel(), helper.absolutePos(pos), config),
                                "can rip " + test.block());
                    }
                });
        finish(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 300, batch = "hungry_node_ripsBlocksOutAndEatsThem")
    public static void ripsBlocksOutAndEatsThem(GameTestHelper helper) {
        // A shell of stone around the node, so every direction it looks in finds a block to rip out.
        for (BlockPos pos : BlockPos.betweenClosed(NODE.offset(-1, -1, -1), NODE.offset(1, 1, 1))) {
            if (!pos.equals(NODE)) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
        AuraNodeBlockEntity node = place(helper, ArcanaNodeTypes.HUNGRY, new AspectStack(ArcanaAspects.FIRE, 5));
        helper.succeedWhen(() -> {
            long stone = BlockPos.betweenClosedStream(NODE.offset(-1, -1, -1), NODE.offset(1, 1, 1))
                    .filter(pos -> helper.getBlockState(pos).is(Blocks.STONE)).count();
            check(helper, stone < 26, "a stone block was ripped out");
            check(helper, node.getMaxVis(ArcanaAspects.EARTH) > 0, "the node ate the stone it ripped out");
            clear(helper);
        });
    }
}
