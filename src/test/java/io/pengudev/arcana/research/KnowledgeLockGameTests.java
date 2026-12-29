package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.research.KnowledgeLocked;
import io.pengudev.arcana.common.research.KnowledgeLocks;
import io.pengudev.arcana.datagen.research.ResearchIds;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class KnowledgeLockGameTests {

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aLockedThingNeedsAllItsKnowledge(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        KnowledgeLocked locked = () -> List.of(ResearchIds.Knowledge.ALCHEMY, ResearchIds.Knowledge.ARCANE_CRAFTING);
        check(KnowledgeLocks.canUse(player, Items.STICK), "anything not locked is usable");
        check(!KnowledgeLocks.canUse(player, locked), "not usable with none of it");
        ArcanaAPI.get().knowledge().forceUnlock(player, Objects.requireNonNull(
                ArcanaAPI.get().knowledge().get(ResearchIds.Knowledge.ALCHEMY)));
        check(!KnowledgeLocks.canUse(player, locked), "nor with only some");
        ArcanaAPI.get().knowledge().forceUnlock(player, Objects.requireNonNull(
                ArcanaAPI.get().knowledge().get(ResearchIds.Knowledge.ARCANE_CRAFTING)));
        check(KnowledgeLocks.canUse(player, locked), "usable with all of it");
        helper.succeed();
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            throw new GameTestAssertException(what);
        }
    }
}
