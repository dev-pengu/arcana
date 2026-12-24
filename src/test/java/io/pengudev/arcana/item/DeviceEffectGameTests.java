package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeDrawing;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaDeviceEffects;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.common.wand.DeviceEffects;
import io.pengudev.arcana.common.wand.Wrench;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.module.WandAPI;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceModifiers;
import io.pengudev.arcana.wand.DeviceProperties;
import io.pengudev.arcana.wand.DeviceProperty;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/** Bonus effects of casting device cores and caps. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class DeviceEffectGameTests {

    private static final BlockPos NODE = new BlockPos(1, 2, 1);
    private static final BlockPos BLOCK = new BlockPos(1, 2, 1);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static WandAPI wand() {
        return ArcanaAPI.get().wand();
    }

    private static ItemStack wand(Core core, Cap cap) {
        return ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), core, cap);
    }

    private static VisHandler vis(ItemStack device) {
        return device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static AuraNode node(GameTestHelper helper, float fire) {
        AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                ArcanaNodeTypes.NORMAL, NodeModifier.NORMAL, AspectList.of(new AspectStack(ArcanaAspects.FIRE, fire)));
        if (node == null) {
            helper.fail("Couldn't place a node");
        }
        return node;
    }

    /** Runs the test with vis config changed, putting it back after. */
    private static void withConfig(Consumer<VisConfig> change, Runnable test) {
        VisConfig config = ConfigModules.get(VisConfig.class);
        int regenTicks = config.deviceRegenTicks;
        double regenLimit = config.deviceRegenLimit;
        double damageChance = config.drainDamageChance;
        double collapseChance = config.collapseChance;
        double silver = config.silverNodeDamageMultiplier;
        try {
            change.accept(config);
            test.run();
        } finally {
            config.deviceRegenTicks = regenTicks;
            config.deviceRegenLimit = regenLimit;
            config.drainDamageChance = damageChance;
            config.collapseChance = collapseChance;
            config.silverNodeDamageMultiplier = silver;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void deviceHasItsCoreAndCapEffects(GameTestHelper helper) {
        ItemStack device = wand(ArcanaParts.MECHANICAL, ArcanaParts.MECHANICAL_CAP);
        List<DeviceEffect> effects = ArcanaAPI.get().wand().getEffects(device);
        // Both parts give the wrench, which applies once.
        checkEquals(helper, ArcanaParts.MECHANICAL.effects().size() + ArcanaParts.MECHANICAL_CAP.effects().size() - 1,
                effects.size(), "effects");
        checkEquals(helper, ArcanaDeviceEffects.FASTER_CASTING, effects.get(0), "core's effects first");
        checkEquals(helper, 1L, effects.stream().filter(effect -> effect == ArcanaDeviceEffects.WRENCH).count(),
                "wrenches");
        check(helper, wand().getProperty(device, DeviceProperties.WRENCH), "a mechanical device is a wrench");
        check(helper, !wand().getProperty(wand(ArcanaParts.GREATWOOD, ArcanaParts.GOLD), DeviceProperties.WRENCH),
                "a greatwood device isn't");
        checkEquals(helper, List.of(), ArcanaAPI.get().wand().getEffects(new ItemStack(ArcanaWandItems.WAND.get())),
                "effects of a bare wand");
        helper.succeed();
    }

    /** An ice core with thaumium caps holds 150 water; it regenerates to 10% of that, 15. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void regenFillsToItsLimit(GameTestHelper helper) {
        withConfig(config -> {
            config.deviceRegenTicks = 1;
            config.deviceRegenLimit = 0.1;
        }, () -> {
            ItemStack device = wand(ArcanaParts.ICE, ArcanaParts.THAUMIUM);
            VisHandler vis = vis(device);
            ServerPlayer player = player(helper);
            for (int i = 0; i < 5; i++) {
                ArcanaDeviceEffects.WATER_REGEN.inventoryTick(device, vis, player);
            }
            checkEquals(helper, 5F, vis.getVis(ArcanaAspects.WATER), "water after 5 regens");
            for (int i = 0; i < 30; i++) {
                ArcanaDeviceEffects.WATER_REGEN.inventoryTick(device, vis, player);
            }
            checkEquals(helper, 15F, vis.getVis(ArcanaAspects.WATER), "water stops at the limit");
            checkEquals(helper, 0F, vis.getVis(ArcanaAspects.FIRE), "fire doesn't regenerate");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void clayCoreIsAlwaysFull(GameTestHelper helper) {
        ItemStack device = wand(ArcanaParts.CLAY, ArcanaParts.NETHERITE);
        VisHandler vis = vis(device);
        int capacity = vis.getCapacity(ArcanaAspects.FIRE);
        checkEquals(helper, (float) capacity, vis.getVis(ArcanaAspects.FIRE), "fire held");
        checkEquals(helper, 30F, vis.extract(ArcanaAspects.FIRE, 30, false), "fire taken");
        checkEquals(helper, (float) capacity, vis.getVis(ArcanaAspects.FIRE), "fire held after taking");
        checkEquals(helper, 0F, vis.insert(ArcanaAspects.FIRE, 1, false), "fire added");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void clayCapNeverUsesVis(GameTestHelper helper) {
        VisHandler vis = vis(wand(ArcanaParts.ARCANIUM, ArcanaParts.CLAY_CAP));
        vis.insert(ArcanaAspects.ORDER, 10, false);
        checkEquals(helper, 4F, vis.extract(ArcanaAspects.ORDER, 4, false), "order taken");
        checkEquals(helper, 10F, vis.getVis(ArcanaAspects.ORDER), "order held after taking");
        checkEquals(helper, 10F, vis.extract(ArcanaAspects.ORDER, 15, false), "more than it holds");
        helper.succeed();
    }

    /** Mechanical caps stop with 1 vis left, so the node is never drained to nothing and harmed. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void mechanicalCapsLeaveTheNodeUnharmed(GameTestHelper helper) {
        withConfig(config -> config.drainDamageChance = 1, () -> {
            ItemStack device = wand(ArcanaParts.ARCANIUM, ArcanaParts.MECHANICAL_CAP);
            VisHandler vis = vis(device);
            AuraNode node = node(helper, 5);
            float reserve = wand().getProperty(device, DeviceProperties.NODE_RESERVE);
            checkEquals(helper, ArcanaDeviceEffects.NODE_SAFEGUARD_RESERVE, reserve, "reserve");
            check(helper, wand().getProperty(device, DeviceProperties.DRAW_SPEED) > 1, "mechanical caps draw faster");
            checkEquals(helper, 4F, NodeDrawing.draw(node, vis, 10, reserve, 1), "drawn");
            checkEquals(helper, 1F, node.getVis(ArcanaAspects.FIRE), "left in the node");
            checkEquals(helper, 5, node.getMaxVis(ArcanaAspects.FIRE), "node max");
            check(helper, !NodeDrawing.canDraw(node, vis, reserve), "nothing more to draw");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void silverCapsHarmNodesLess(GameTestHelper helper) {
        withConfig(config -> {
            config.drainDamageChance = 1;
            config.collapseChance = 0;
            config.silverNodeDamageMultiplier = 0;
        }, () -> {
            ItemStack silver = wand(ArcanaParts.GREATWOOD, ArcanaParts.SILVER);
            ItemStack gold = wand(ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
            checkEquals(helper, 0F, wand().getProperty(silver, DeviceProperties.NODE_DAMAGE), "silver multiplier");
            checkEquals(helper, 1F, wand().getProperty(gold, DeviceProperties.NODE_DAMAGE), "gold multiplier");

            AuraNode node = node(helper, 5);
            NodeDrawing.draw(node, vis(gold), 10, 0, wand().getProperty(silver, DeviceProperties.NODE_DAMAGE));
            checkEquals(helper, 5, node.getMaxVis(ArcanaAspects.FIRE), "max after a silver drain");
            node.refill();
            NodeDrawing.draw(node, vis(gold), 10, 0, wand().getProperty(gold, DeviceProperties.NODE_DAMAGE));
            check(helper, node.getMaxVis(ArcanaAspects.FIRE) < 5, "a gold drain harms the node");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void wrenchTurnsBlocksToTheClickedSide(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(BLOCK);
        helper.setBlock(BLOCK, Blocks.PISTON);
        check(helper, Wrench.rotate(helper.getLevel(), pos, Direction.UP, player), "rotated a piston");
        checkEquals(helper, Direction.UP, state(helper).getValue(BlockStateProperties.FACING), "piston facing");
        Wrench.rotate(helper.getLevel(), pos, Direction.UP, player);
        checkEquals(helper, Direction.DOWN, state(helper).getValue(BlockStateProperties.FACING),
                "piston facing after clicking the side it faces");

        helper.setBlock(BLOCK, Blocks.FURNACE);
        Wrench.rotate(helper.getLevel(), pos, Direction.EAST, player);
        checkEquals(helper, Direction.EAST, state(helper).getValue(BlockStateProperties.HORIZONTAL_FACING),
                "furnace facing");
        Wrench.rotate(helper.getLevel(), pos, Direction.UP, player);
        checkEquals(helper, Direction.SOUTH, state(helper).getValue(BlockStateProperties.HORIZONTAL_FACING),
                "furnace turned clockwise from the top");

        helper.setBlock(BLOCK, Blocks.STONE);
        check(helper, !Wrench.rotate(helper.getLevel(), pos, Direction.UP, player), "stone doesn't rotate");
        helper.succeed();
    }

    private static BlockState state(GameTestHelper helper) {
        return helper.getBlockState(BLOCK);
    }

    private static final DeviceProperty<Float> TEST_BONUS = DeviceProperty.sum(Constants.resource("test_bonus"));

    /** Properties any mod makes are combined like Arcana's; other properties ignore the values. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void customPropertiesCombine(GameTestHelper helper) {
        DeviceEffect bonus = new DeviceEffect() {

            @Override
            public ResourceLocation id() {
                return Constants.resource("test_bonus");
            }

            @Override
            public void modify(DeviceModifiers modifiers, ItemStack device) {
                modifiers.apply(TEST_BONUS, 2F);
                modifiers.apply(DeviceProperties.DRAW_SPEED, 3F);
            }
        };
        ItemStack device = wand(ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
        List<DeviceEffect> effects = List.of(bonus, bonus);
        checkEquals(helper, 4F, DeviceEffects.resolve(device, effects, TEST_BONUS), "summed");
        checkEquals(helper, 9F, DeviceEffects.resolve(device, effects, DeviceProperties.DRAW_SPEED), "multiplied");
        checkEquals(helper, false, DeviceEffects.resolve(device, effects, DeviceProperties.WRENCH), "untouched flag");
        checkEquals(helper, 0F, wand().getProperty(device, TEST_BONUS), "a device without the effect");
        checkEquals(helper, 1F, wand().getProperty(new ItemStack(ArcanaWandItems.WAND.get()),
                DeviceProperties.DRAW_SPEED), "a bare wand's draw speed");
        helper.succeed();
    }
}
