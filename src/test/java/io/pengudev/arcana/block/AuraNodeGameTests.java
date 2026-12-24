package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeDrawing;
import io.pengudev.arcana.common.node.NodeEssence;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaSounds;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.research.trigger.ScanTrigger;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.module.NodeAPI;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;
import io.pengudev.arcana.research.DiscoveryGameTests;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.ScanManager;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import com.mojang.authlib.GameProfile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/** Aura nodes: placing, draining and the harm it does, regenerating, saving, and the aspect weights. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AuraNodeGameTests {

    private static final BlockPos NODE = new BlockPos(1, 2, 1);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static AuraNode place(GameTestHelper helper, NodeModifier modifier, AspectStack... aspects) {
        AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                ArcanaNodeTypes.NORMAL, modifier, AspectList.of(aspects));
        if (node == null) {
            helper.fail("Couldn't place a node");
        }
        return node;
    }

    /** Runs the test with node config changed, putting it back after. */
    private static void withConfig(Consumer<VisConfig> change, Runnable test) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        int regenTicks = config.regenTicks;
        double damageChance = config.drainDamageChance;
        double damageFraction = config.drainDamageFraction;
        double collapseChance = config.collapseChance;
        try {
            change.accept(config);
            test.run();
        } finally {
            config.regenTicks = regenTicks;
            config.drainDamageChance = damageChance;
            config.drainDamageFraction = damageFraction;
            config.collapseChance = collapseChance;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void arcanasNodeTypesAreRegistered(GameTestHelper helper) {
        NodeAPI nodes = ArcanaAPI.get().node();
        checkEquals(helper, ArcanaNodeTypes.ALL.size(), nodes.nodeTypes().size(), "types");
        checkEquals(helper, ArcanaNodeTypes.ELDRITCH, nodes.getNodeType(Constants.resource("eldritch")), "eldritch");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void placedNodeStartsFull(GameTestHelper helper) {
        AuraNode node = place(helper, NodeModifier.BRIGHT, new AspectStack(ArcanaAspects.FIRE, 30),
                new AspectStack(ArcanaAspects.ORDER, 12));
        helper.assertBlockPresent(ArcanaBlocks.AURA_NODE.get(), NODE);
        checkEquals(helper, NodeModifier.BRIGHT, node.getModifier(), "modifier");
        checkEquals(helper, List.of(ArcanaAspects.FIRE, ArcanaAspects.ORDER), node.getAspects(), "aspects");
        checkEquals(helper, 30F, node.getVis(ArcanaAspects.FIRE), "fire");
        checkEquals(helper, 30, node.getMaxVis(ArcanaAspects.FIRE), "fire max");
        checkEquals(helper, 12F, node.getVis(ArcanaAspects.ORDER), "order");
        checkEquals(helper, 0F, node.getVis(ArcanaAspects.WATER), "water");
        checkEquals(helper, node, ArcanaAPI.get().node().getNode(helper.getLevel(), helper.absolutePos(NODE)),
                "found node");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drainTakesWhatTheNodeHolds(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 20));
            checkEquals(helper, 5F, node.drain(ArcanaAspects.FIRE, 5, true), "simulated");
            checkEquals(helper, 20F, node.getVis(ArcanaAspects.FIRE), "after simulating");
            checkEquals(helper, 5F, node.drain(ArcanaAspects.FIRE, 5, false), "drained");
            checkEquals(helper, 15F, node.getVis(ArcanaAspects.FIRE), "after draining");
            checkEquals(helper, 0F, node.drain(ArcanaAspects.WATER, 5, false), "missing aspect");
            try {
                node.drain(ArcanaAspects.FIRE, -1, false);
                helper.fail("A negative drain should have thrown");
            } catch (IllegalArgumentException expected) {
                // expected
            }
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drainingAnAspectEmptyCanLowerItsMax(GameTestHelper helper) {
        withConfig(config -> {
            config.drainDamageChance = 1;
            config.drainDamageFraction = 0.2;
            config.collapseChance = 0;
        }, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 20),
                    new AspectStack(ArcanaAspects.WATER, 10));
            node.drain(ArcanaAspects.FIRE, 19, false);
            checkEquals(helper, 20, node.getMaxVis(ArcanaAspects.FIRE), "max after stopping short");
            node.drain(ArcanaAspects.FIRE, 5, false);
            checkEquals(helper, 16, node.getMaxVis(ArcanaAspects.FIRE), "max after emptying");
            checkEquals(helper, 0F, node.getVis(ArcanaAspects.FIRE), "fire left");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aspectWithNoMaxLeftIsLost(GameTestHelper helper) {
        withConfig(config -> {
            config.drainDamageChance = 1;
            config.collapseChance = 0;
        }, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 1),
                    new AspectStack(ArcanaAspects.WATER, 10));
            node.drain(ArcanaAspects.FIRE, 1, false);
            checkEquals(helper, List.of(ArcanaAspects.WATER), node.getAspects(), "aspects left");
            helper.assertBlockPresent(ArcanaBlocks.AURA_NODE.get(), NODE);
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void emptiedNodeCanCollapse(GameTestHelper helper) {
        withConfig(config -> {
            config.drainDamageChance = 0;
            config.collapseChance = 1;
        }, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 5),
                    new AspectStack(ArcanaAspects.WATER, 5));
            node.drain(ArcanaAspects.FIRE, 5, false);
            helper.assertBlockPresent(ArcanaBlocks.AURA_NODE.get(), NODE);
            node.drain(ArcanaAspects.WATER, 5, false);
            helper.assertBlockNotPresent(ArcanaBlocks.AURA_NODE.get(), NODE);
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void nodesRegenerateUnlessFading(GameTestHelper helper) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        int regenTicks = config.regenTicks;
        double damageChance = config.drainDamageChance;
        config.regenTicks = 1;
        config.drainDamageChance = 0;
        AuraNode normal = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 20));
        AuraNode fading = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE.east(2)),
                ArcanaNodeTypes.NORMAL, NodeModifier.FADING, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 20)));
        normal.drain(ArcanaAspects.FIRE, 10, false);
        fading.drain(ArcanaAspects.FIRE, 10, false);
        helper.runAfterDelay(10, () -> {
            config.regenTicks = regenTicks;
            config.drainDamageChance = damageChance;
            check(helper, normal.getVis(ArcanaAspects.FIRE) > 10, "normal node should have regenerated, has " +
                    normal.getVis(ArcanaAspects.FIRE));
            check(helper, normal.getVis(ArcanaAspects.FIRE) <= 20, "normal node went past its max");
            checkEquals(helper, 10F, fading.getVis(ArcanaAspects.FIRE), "fading node");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void nodeSavesAndLoads(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                    ArcanaNodeTypes.ELDRITCH, NodeModifier.PALE, AspectList.of(
                            new AspectStack(ArcanaAspects.CHAOS, 25), new AspectStack(ArcanaAspects.DARKNESS, 8)));
            node.drain(ArcanaAspects.CHAOS, 2.5F, false);
            AuraNodeBlockEntity saved = (AuraNodeBlockEntity) node;
            AuraNodeBlockEntity loaded = ArcanaBlockEntities.AURA_NODE.get().create(saved.getBlockPos(),
                    saved.getBlockState());
            loaded.load(saved.saveWithoutMetadata());
            checkEquals(helper, ArcanaNodeTypes.ELDRITCH, loaded.getNodeType(), "type");
            checkEquals(helper, NodeModifier.PALE, loaded.getModifier(), "modifier");
            checkEquals(helper, node.getAspects(), loaded.getAspects(), "aspects");
            checkEquals(helper, 22.5F, loaded.getVis(ArcanaAspects.CHAOS), "chaos");
            checkEquals(helper, 25, loaded.getMaxVis(ArcanaAspects.CHAOS), "chaos max");
            checkEquals(helper, 8F, loaded.getVis(ArcanaAspects.DARKNESS), "darkness");
        });
        helper.succeed();
    }

    /** From the generated default node_aspects file. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void weightsFollowBiomeAndType(GameTestHelper helper) {
        NodeAPI nodes = ArcanaAPI.get().node();
        Holder<Biome> desert = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.DESERT);
        Holder<Biome> plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.PLAINS);
        Map<Aspect, Integer> desertNormal = nodes.aspectWeights(desert, ArcanaNodeTypes.NORMAL);
        Map<Aspect, Integer> plainsNormal = nodes.aspectWeights(plains, ArcanaNodeTypes.NORMAL);
        Map<Aspect, Integer> plainsEldritch = nodes.aspectWeights(plains, ArcanaNodeTypes.ELDRITCH);
        check(helper, desertNormal.get(ArcanaAspects.FIRE) > plainsNormal.get(ArcanaAspects.FIRE),
                "deserts should favour fire: " + desertNormal + " vs " + plainsNormal);
        check(helper, plainsEldritch.get(ArcanaAspects.CHAOS) > plainsNormal.get(ArcanaAspects.CHAOS),
                "eldritch nodes should favour chaos: " + plainsEldritch);
        check(helper, plainsEldritch.get(ArcanaAspects.ORDER) < plainsNormal.get(ArcanaAspects.ORDER),
                "eldritch nodes should disfavour order: " + plainsEldritch);
        check(helper, !plainsNormal.containsKey(ArcanaAspects.DARKNESS), "normal plains nodes have no darkness");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void rolledAspectsAreScaledByModifier(GameTestHelper helper) {
        Holder<Biome> plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.PLAINS);
        NodeType type = ArcanaNodeTypes.NORMAL;
        AspectList bright = ArcanaAPI.get().node().rollAspects(plains, type, NodeModifier.BRIGHT, 3, 20, 20,
                helper.getLevel().random);
        checkEquals(helper, 3, bright.size(), "aspect count");
        for (AspectStack stack : bright) {
            checkEquals(helper, 30F, stack.getAmount(), stack.getAspect() + " max");
        }
        helper.succeed();
    }

    /** A fake player three blocks west of {@link #NODE}, looking straight at it. */
    private static ServerPlayer lookingAtNode(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_node_test"));
        // The template is a single block, so clear the line of sight around the node.
        for (int x = -3; x < NODE.getX(); x++) {
            for (int y = NODE.getY() - 2; y <= NODE.getY() + 1; y++) {
                helper.setBlock(new BlockPos(x, y, NODE.getZ()), Blocks.AIR);
            }
        }
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(NODE));
        player.moveTo(centre.x - 3, centre.y - player.getEyeHeight(), centre.z, -90, 0);
        // Face east (+X), toward the node: set every rotation, since a fake player keeps stale ones.
        player.setYRot(-90);
        player.yRotO = -90;
        player.setYHeadRot(-90);
        player.setXRot(0);
        player.xRotO = 0;
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void nodeScanTargetRoundTrips(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ScanTarget target = ScanTarget.ofNode(id);
        checkEquals(helper, "node:" + id, target.toString(), "string form");
        checkEquals(helper, target, ScanTarget.parse(target.toString()), "parsed back");
        checkEquals(helper, id, target.nodeId(), "node id");
        checkEquals(helper, null, target.playerId(), "not a player");
        check(helper, new ScanTrigger(ScanTarget.Type.BLOCK, ArcanaBlocks.AURA_NODE.getId(), false).matches(target),
                "scanning any node meets a trigger for the aura node block");
        helper.succeed();
    }

    /** A player looking straight at a node finds it, and scanning it gives a few points of each aspect, once. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void scanningANodeGivesPointsOfEachAspect(GameTestHelper helper) {
        AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 30),
                new AspectStack(ArcanaAspects.ORDER, 12));
        ServerPlayer player = lookingAtNode(helper);
        DiscoveryGameTests.discoverEverything(player);

        ScanTargeting.Looked looked = ScanTargeting.lookedAt(player);
        check(helper, looked != null && looked.node() == node, "should be looking at the node, got " + looked +
                " eye " + player.getEyePosition() + " look " + player.getViewVector(1) + " node " +
                Vec3.atCenterOf(helper.absolutePos(NODE)) +
                " level " + (player.level() == helper.getLevel()));
        checkEquals(helper, List.of(ScanTarget.ofNode(node.getId())), looked.targets(), "targets");

        ScanResult result = ScanManager.scan(player, looked.targets(), looked.knownPoints());
        checkEquals(helper, Outcome.SCANNED, result.outcome(), "first scan");
        int points = ScanAPI.NODE_ASPECT_POINTS;
        checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.FIRE, points),
                new AspectStack(ArcanaAspects.ORDER, points)), result.points(), "points");
        checkEquals(helper, Outcome.ALREADY_SCANNED,
                ScanManager.scan(player, looked.targets(), looked.knownPoints()).outcome(), "second scan");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenNodeDropsEssencesOfItsVis(GameTestHelper helper) {
        AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 30),
                new AspectStack(ArcanaAspects.AURA, 24), new AspectStack(ArcanaAspects.WATER, 11));
        // Only current vis counts: drain fire from 30 to 25, still 2 essences.
        node.drain(ArcanaAspects.FIRE, 5, false);
        helper.getLevel().destroyBlock(helper.absolutePos(NODE), true);
        helper.assertBlockNotPresent(ArcanaBlocks.AURA_NODE.get(), NODE);
        Map<Aspect, Integer> dropped = new HashMap<>();
        for (ItemEntity item : helper.getEntities(EntityType.ITEM, NODE, 3)) {
            ItemStack stack = item.getItem();
            if (stack.is(ArcanaItems.ESSENCE.get())) {
                dropped.merge(EssenceItem.getAspect(stack), stack.getCount(), Integer::sum);
            }
            item.discard();
        }
        // 1 essence per 12 vis of each aspect, rounded down: 25 fire is 2, 24 aura 2, and 11 water none.
        checkEquals(helper, Map.of(ArcanaAspects.FIRE, 2, ArcanaAspects.AURA, 2), dropped, "essences dropped");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theVisPerEssenceIsConfigurable(GameTestHelper helper) {
        withConfig(config -> config.nodeVisPerEssence = 5, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.EARTH, 11));
            List<ItemStack> drops = NodeEssence.drops(node);
            checkEquals(helper, 1, drops.size(), "stacks");
            checkEquals(helper, 2, drops.get(0).getCount(), "earth essences");
            checkEquals(helper, ArcanaAspects.EARTH, EssenceItem.getAspect(drops.get(0)), "aspect");
            helper.getLevel().removeBlock(helper.absolutePos(NODE), false);
        });
        helper.succeed();
    }

    /** A greatwood wand with gold caps: 50 of each primal. */
    private static ItemStack wand() {
        return ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
    }

    private static VisHandler vis(ItemStack device) {
        return device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drawingTakesOnlyWhatTheDeviceHolds(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 20),
                    new AspectStack(ArcanaAspects.ICE, 10));
            VisHandler vis = vis(wand());
            checkEquals(helper, 5F, NodeDrawing.draw(node, vis, 5), "drawn");
            checkEquals(helper, 5F, vis.getVis(ArcanaAspects.FIRE), "fire in the wand");
            checkEquals(helper, 15F, node.getVis(ArcanaAspects.FIRE), "fire left in the node");
            checkEquals(helper, 10F, node.getVis(ArcanaAspects.ICE), "ice, which wands can't hold, is left alone");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drawingTakesOneAspectAtATime(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 6),
                    new AspectStack(ArcanaAspects.WATER, 10));
            VisHandler vis = vis(wand());
            checkEquals(helper, ArcanaAspects.FIRE, NodeDrawing.next(node, vis), "first aspect");
            checkEquals(helper, 4F, NodeDrawing.draw(node, vis, 4), "first draw");
            checkEquals(helper, 10F, node.getVis(ArcanaAspects.WATER), "water untouched while fire is drawn");
            checkEquals(helper, 2F, NodeDrawing.draw(node, vis, 4), "the last of the fire");
            checkEquals(helper, ArcanaAspects.WATER, NodeDrawing.next(node, vis), "then water");
            checkEquals(helper, 4F, NodeDrawing.draw(node, vis, 4), "water drawn");
            checkEquals(helper, 6F, vis.getVis(ArcanaAspects.FIRE), "fire in the wand");
            checkEquals(helper, 4F, vis.getVis(ArcanaAspects.WATER), "water in the wand");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drawingStopsWhenTheDeviceIsFull(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 20));
            VisHandler vis = vis(wand());
            vis.insert(ArcanaAspects.FIRE, vis.getCapacity(ArcanaAspects.FIRE) - 2, false);
            checkEquals(helper, 2F, NodeDrawing.draw(node, vis, 5), "drawn into the last of the room");
            checkEquals(helper, 18F, node.getVis(ArcanaAspects.FIRE), "fire left in the node");
            check(helper, !NodeDrawing.canDraw(node, vis), "a full wand can't draw more");
        });
        helper.succeed();
    }

    /** Holding right click on a node with a wand draws from it over the following ticks. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void holdingUseOnANodeDrawsIntoTheWand(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 0, () -> {
            AuraNode node = place(helper, NodeModifier.NORMAL, new AspectStack(ArcanaAspects.FIRE, 40));
            ServerPlayer player = lookingAtNode(helper);
            ItemStack wand = wand();
            player.setItemInHand(InteractionHand.MAIN_HAND, wand);
            wand.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            check(helper, player.isUsingItem(), "the wand should start drawing");
            int duration = wand.getUseDuration();
            for (int tick = 0; tick < 20; tick++) {
                wand.getItem().onUseTick(helper.getLevel(), player, wand, duration - tick);
            }
            float drawn = vis(wand).getVis(ArcanaAspects.FIRE);
            check(helper, drawn > 0, "the wand should have drawn fire");
            checkEquals(helper, 40F - drawn, node.getVis(ArcanaAspects.FIRE), "fire left in the node");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void eachTypeHumsItsOwnSound(GameTestHelper helper) {
        for (NodeType type : ArcanaNodeTypes.ALL) {
            check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(type.ambientSound()),
                    type + "'s hum " + type.ambientSound() + " is a registered sound");
        }
        check(helper, ArcanaNodeTypes.NORMAL.ambientSound().equals(ArcanaSounds.NODE_AMBIENT.getId()),
                "normal nodes hum the plain hum");
        check(helper, ArcanaNodeTypes.ELDRITCH.ambientSound().equals(ArcanaSounds.NODE_AMBIENT_NEGATIVE.getId()) &&
                ArcanaNodeTypes.TAINTED.ambientSound().equals(ArcanaSounds.NODE_AMBIENT_NEGATIVE.getId()),
                "eldritch and tainted nodes hum the dark hum");
        check(helper, ArcanaNodeTypes.HUNGRY.ambientSound().equals(ArcanaSounds.NODE_AMBIENT_HUNGRY.getId()),
                "hungry nodes churn");
        NodeType addon = new NodeType(new ResourceLocation("arcana_test", "plain"),
                new ResourceLocation("arcana_test", "textures/node/plain.png"));
        check(helper, addon.ambientSound().equals(NodeType.DEFAULT_AMBIENT_SOUND),
                "a type that names no hum hums the plain one");
        helper.succeed();
    }
}
