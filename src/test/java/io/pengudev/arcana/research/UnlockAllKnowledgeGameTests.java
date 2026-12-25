package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.tree.LiteralCommandNode;

import java.util.UUID;

/** {@code /arcana knowledge unlock <targets> all}. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnlockAllKnowledgeGameTests {

    private static ServerPlayer player(GameTestHelper helper) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void unlockingAllGivesEveryKnowledge(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ArcanaAPI.get().knowledge().forceUnlock(player, ResearchData.server().knowledge()
                .get(Constants.resource("aspect_theory")));
        // Counted after, as aspect theory may unlock automatic knowledge along with it
        long missing = ResearchData.server().knowledge().values().stream()
                .filter(knowledge -> !ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge))
                .count();
        int added = KnowledgeManager.forceUnlockAll(player).size();
        if (added != missing) {
            helper.fail("expected " + missing + " newly unlocked, got " + added);
        }
        for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
            if (!ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge)) {
                helper.fail("missing " + knowledge.id());
            }
        }
        if (!KnowledgeManager.forceUnlockAll(player).isEmpty()) {
            helper.fail("a second time unlocks nothing new");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void allIsTheCommandsOwnWordNotAKnowledgeId(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ParseResults<CommandSourceStack> parsed = server.getCommands().getDispatcher()
                .parse("arcana knowledge unlock @a all", server.createCommandSourceStack());
        var nodes = parsed.getContext().getNodes();
        if (parsed.getReader().canRead() || nodes.isEmpty() ||
                !(nodes.get(nodes.size() - 1).getNode() instanceof LiteralCommandNode<?> literal) ||
                !literal.getLiteral().equals("all") || parsed.getContext().getCommand() == null) {
            helper.fail("didn't parse as the unlock all command");
        }
        helper.succeed();
    }
}
