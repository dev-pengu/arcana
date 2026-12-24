package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.GogglesItem;
import io.pengudev.arcana.common.item.MonocleItem;
import io.pengudev.arcana.common.node.NodeSight;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.node.NodeRevealer;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.UUID;

/** The Goggles of Revealing and the Research Monocle letting their wearer see aura nodes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class GogglesGameTests {

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_goggles_test"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void wornGogglesRevealNodes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        check(helper, !NodeSight.canSeeNodes(player), "nodes are hidden without goggles");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
        check(helper, NodeSight.wearsRevealer(player), "goggles on the head count as worn");
        check(helper, NodeSight.canSeeNodes(player), "worn goggles reveal nodes");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        check(helper, !NodeSight.canSeeNodes(player), "another helmet doesn't");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void heldGogglesDoNotRevealNodes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
        check(helper, !NodeSight.canSeeNodes(player), "goggles only work when worn");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void gogglesAreAHelmet(GameTestHelper helper) {
        GogglesItem goggles = ArcanaItems.GOGGLES_OF_REVEALING.get();
        check(helper, goggles instanceof NodeRevealer, "goggles are a node revealer");
        check(helper, goggles.getEquipmentSlot() == EquipmentSlot.HEAD, "worn on the head");
        check(helper, new ItemStack(goggles).is(CustomTags.CURIOS_HEAD), "wearable in a Curios head slot");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void wornMonocleRevealsNodes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ArcanaItems.RESEARCH_MONOCLE.get()));
        check(helper, !NodeSight.canSeeNodes(player), "a held monocle doesn't reveal nodes");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArcanaItems.RESEARCH_MONOCLE.get()));
        check(helper, NodeSight.canSeeNodes(player), "a worn monocle reveals nodes");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void monocleHasItsOwnCuriosSlot(GameTestHelper helper) {
        MonocleItem monocle = ArcanaItems.RESEARCH_MONOCLE.get();
        check(helper, monocle instanceof NodeRevealer, "the monocle is a node revealer");
        check(helper, monocle.getEquipmentSlot() == EquipmentSlot.HEAD, "worn in the helmet slot");
        ItemStack stack = new ItemStack(monocle);
        check(helper, stack.is(CustomTags.CURIOS_MONOCLE), "wearable in the Curios monocle slot");
        check(helper, !stack.is(CustomTags.CURIOS_HEAD), "not in the Curios head slot");
        helper.succeed();
    }
}
