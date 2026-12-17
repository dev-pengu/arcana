package io.pengudev.arcana.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcanumGameTests {

    @GameTest(template = "empty")
    public static void rightClickOpensAndClosingClears(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.setItemInHand(InteractionHand.MAIN_HAND, ArcanaItems.ARCANUM.asStack());

        if (ArcanumItem.isOpen(player.getMainHandItem())) {
            helper.fail("A new arcanum should be closed");
        }
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!ArcanumItem.isOpen(player.getMainHandItem())) {
            helper.fail("Right-clicking a closed arcanum should open it");
        }
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!ArcanumItem.isOpen(player.getMainHandItem())) {
            helper.fail("Right-clicking an open arcanum should leave it open");
        }
        if (!ArcanumItem.closeHeld(player)) {
            helper.fail("closeHeld should report the open book it closed");
        }
        ItemStack closed = player.getMainHandItem();
        if (ArcanumItem.isOpen(closed)) {
            helper.fail("closeHeld should close the book");
        }
        if (closed.hasTag()) {
            helper.fail("A closed arcanum should have no tag left, so it stacks and compares like a new one");
        }
        if (ArcanumItem.closeHeld(player)) {
            helper.fail("closeHeld should report nothing when no book was open");
        }
        helper.succeed();
    }
}
