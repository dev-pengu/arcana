package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.ForgeCommonEventListener;
import io.pengudev.arcana.server.research.KnowledgeSavedData;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.UUID;

/** A player who unlocked knowledge that has since been removed, e.g. by a datapack or an update. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class RemovedKnowledgeGameTests {

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPlayerWithRemovedKnowledgeCanLogIn(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        var known = KnowledgeSavedData.get(player.server).get(player.getUUID());
        known.add(Constants.resource("aspect_theory"));
        known.add(new ResourceLocation("arcana", "removed_knowledge"));
        ForgeCommonEventListener.playerLoggedIn(new PlayerEvent.PlayerLoggedInEvent(player));
        helper.succeed();
    }
}
