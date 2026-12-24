package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeDrawing;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.research.KnowledgeImpl;
import io.pengudev.arcana.common.wand.ArcanaDeviceEffects;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.module.WandAPI;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeUnlock;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Device effects granted by knowledge: node draw speed and node preservation. Uses the test-only knowledge in
 * {@code data/arcana_test/arcana/knowledge}.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ResearchDeviceEffectGameTests {

    private static final BlockPos NODE = new BlockPos(1, 2, 1);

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
        return wand().createDevice(ArcanaWandItems.WAND.get(), core, cap);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static void unlock(ServerPlayer player, String path) {
        Knowledge knowledge = Objects.requireNonNull(
                ArcanaAPI.get().knowledge().get(new ResourceLocation("arcana_test", path)),
                "missing test knowledge " + path);
        ArcanaAPI.get().knowledge().forceUnlock(player, knowledge);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void researchEffectsAreRegistered(GameTestHelper helper) {
        checkEquals(helper, ArcanaDeviceEffects.DOUBLE_DRAW, wand().getEffect(Constants.resource("double_draw")),
                "double draw");
        checkEquals(helper, ArcanaDeviceEffects.NODE_PRESERVATION,
                wand().getEffect(Constants.resource("node_preservation")), "node preservation");
        check(helper, wand().effects().contains(ArcanaDeviceEffects.WRENCH), "part effects are registered too");
        helper.succeed();
    }

    /**
     * Unlocks keep their file order and are written back as read. Unknown types and ids still load, and only the
     * device effects that exist apply.
     */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void knowledgeFileListsItsUnlocks(GameTestHelper helper) {
        KnowledgeImpl knowledge = KnowledgeImpl.Unlinked.read(Constants.resource("test"), JsonParser.parseString("""
                {"unlocks": [
                  {"type": "arcana:device_effect", "id": "arcana:double_draw"},
                  {"type": "arcana:device_effect", "id": "arcana:not_an_effect"},
                  {"type": "arcana_test:not_a_type", "id": "arcana:something"}
                ]}
                """).getAsJsonObject()).link(List.of());
        checkEquals(helper, List.of(
                new KnowledgeUnlock(KnowledgeUnlock.DEVICE_EFFECT, Constants.resource("double_draw")),
                new KnowledgeUnlock(KnowledgeUnlock.DEVICE_EFFECT, Constants.resource("not_an_effect")),
                new KnowledgeUnlock(new ResourceLocation("arcana_test", "not_a_type"),
                        Constants.resource("something"))),
                knowledge.unlocks(), "unlocks");
        checkEquals(helper, List.of(Constants.resource("double_draw"), Constants.resource("not_an_effect")),
                knowledge.unlocks(KnowledgeUnlock.DEVICE_EFFECT), "device effect unlocks");
        KnowledgeImpl again = KnowledgeImpl.Unlinked.read(knowledge.id(), knowledge.serialize()).link(List.of());
        checkEquals(helper, knowledge.unlocks(), again.unlocks(), "unlocks after a round trip");

        KnowledgeImpl plain = KnowledgeImpl.Unlinked.read(Constants.resource("plain"),
                JsonParser.parseString("{}").getAsJsonObject()).link(List.of());
        checkEquals(helper, List.of(), plain.unlocks(), "unlocks of plain knowledge");
        check(helper, !plain.serialize().has("unlocks"), "plain knowledge writes no unlocks");
        helper.succeed();
    }

    /** Double draw speed doubles; triple replaces it rather than stacking to 6x, and still stacks with parts. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drawSpeedResearchUpgrades(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack device = wand(ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
        checkEquals(helper, 1F, wand().getProperty(device, player, DeviceProperties.DRAW_SPEED), "before research");

        unlock(player, "double_draw");
        checkEquals(helper, 2F, wand().getProperty(device, player, DeviceProperties.DRAW_SPEED), "double");
        checkEquals(helper, 1F, wand().getProperty(device, DeviceProperties.DRAW_SPEED), "without the holder");

        unlock(player, "triple_draw");
        checkEquals(helper, 3F, wand().getProperty(device, player, DeviceProperties.DRAW_SPEED), "triple");
        List<DeviceEffect> effects = wand().getEffects(device, player);
        check(helper, effects.contains(ArcanaDeviceEffects.TRIPLE_DRAW) &&
                !effects.contains(ArcanaDeviceEffects.DOUBLE_DRAW), "triple replaces double: " + effects);

        float mechanical = (float) ConfigModules.get(VisConfig.class).mechanicalDrawMultiplier;
        ItemStack mechanicalDevice = wand(ArcanaParts.ARCANIUM, ArcanaParts.MECHANICAL_CAP);
        checkEquals(helper, 3F * mechanical,
                wand().getProperty(mechanicalDevice, player, DeviceProperties.DRAW_SPEED), "with mechanical caps");
        helper.succeed();
    }

    /** Node preservation leaves 1 vis, as mechanical caps do, so drawing never harms the node. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void nodePreservationLeavesTheNodeUnharmed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack device = wand(ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
        checkEquals(helper, 0F, wand().getProperty(device, player, DeviceProperties.NODE_RESERVE), "before research");
        unlock(player, "node_preservation");
        float reserve = wand().getProperty(device, player, DeviceProperties.NODE_RESERVE);
        checkEquals(helper, ArcanaDeviceEffects.NODE_SAFEGUARD_RESERVE, reserve, "reserve");

        AuraNode node = ArcanaAPI.get().node().placeNode(helper.getLevel(), helper.absolutePos(NODE),
                ArcanaNodeTypes.NORMAL, NodeModifier.NORMAL, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 5)));
        if (node == null) {
            helper.fail("Couldn't place a node");
            return;
        }
        VisHandler vis = device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow();
        checkEquals(helper, 4F, NodeDrawing.draw(node, vis, 10, reserve, 1), "drawn");
        checkEquals(helper, 1F, node.getVis(ArcanaAspects.FIRE), "left in the node");
        checkEquals(helper, 5, node.getMaxVis(ArcanaAspects.FIRE), "node max");
        helper.succeed();
    }
}
