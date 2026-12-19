package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.event.KnowledgeEvent;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.module.ResearchAPI;
import io.pengudev.arcana.research.arcanum.ResearchEntry;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Checks unlocking, revoking and arcanum visibility against Arcana's sample research data:
 * {@code arcana:arcane_crafting} needs {@code arcana:aspect_theory}, and its entry is hidden and a
 * child of the {@code arcana:aspect_theory} entry.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class KnowledgeGameTests {

    /**
     * A new player with no knowledge. {@code GameTestHelper#makeMockServerPlayerInLevel} crashes under
     * Forge 1.20.1 (its mock connection has no channel), so this uses a fake player instead, which
     * also checks that knowledge changes don't try to sync to players without a connection.
     */
    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static KnowledgeAPI knowledge() {
        return ArcanaAPI.get().knowledge();
    }

    private static Knowledge get(String path) {
        return Objects.requireNonNull(knowledge().get(Constants.resource(path)), "missing sample knowledge " + path);
    }

    private static ResearchEntry entry(String path) {
        return Objects.requireNonNull(ArcanaAPI.get().research().getEntry(Constants.resource(path)),
                "missing sample entry " + path);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = "empty")
    public static void strictUnlockNeedsPrerequisites(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Knowledge theory = get("aspect_theory");
        Knowledge crafting = get("arcane_crafting");

        checkEquals(helper, UnlockResult.MISSING_PREREQUISITES, knowledge().unlock(player, crafting), "first unlock");
        check(helper, !knowledge().canUnlock(player, crafting), "canUnlock before prerequisite");
        checkEquals(helper, List.of(theory), knowledge().getMissingPrerequisites(player, crafting), "missing");

        checkEquals(helper, UnlockResult.UNLOCKED, knowledge().unlock(player, theory), "prerequisite unlock");
        checkEquals(helper, UnlockResult.ALREADY_UNLOCKED, knowledge().unlock(player, theory), "repeat unlock");
        check(helper, knowledge().canUnlock(player, crafting), "canUnlock after prerequisite");
        checkEquals(helper, UnlockResult.UNLOCKED, knowledge().unlock(player, crafting), "second unlock");
        check(helper, knowledge().hasUnlocked(player, crafting), "has knowledge after unlock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forceUnlockAddsPrerequisitesFirst(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<Knowledge> added = knowledge().forceUnlock(player, get("arcane_crafting"));
        checkEquals(helper, List.of(get("aspect_theory"), get("arcane_crafting")), added, "unlocked");
        checkEquals(helper, List.of(), knowledge().forceUnlock(player, get("arcane_crafting")), "second force");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void revokeCascadesToDependents(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        knowledge().forceUnlock(player, get("arcane_crafting"));

        List<Knowledge> revoked = knowledge().revoke(player, get("aspect_theory"));
        // primal_aspects is automatic and came with aspect_theory, so it depends on it too
        checkEquals(helper, List.of(get("aspect_theory"), get("arcane_crafting"), get("primal_aspects")), revoked,
                "revoked");
        checkEquals(helper, 0, knowledge().getUnlocked(player).size(), "left after revoke");
        checkEquals(helper, List.of(), knowledge().revoke(player, get("aspect_theory")), "second revoke");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cancelledUnlockIsNotSaved(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Consumer<KnowledgeEvent.Unlock> cancel = event -> {
            if (event.getEntity() == player) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(cancel);
        try {
            checkEquals(helper, UnlockResult.CANCELLED, knowledge().unlock(player, get("aspect_theory")), "unlock");
            check(helper, !knowledge().hasUnlocked(player, get("aspect_theory")), "has knowledge after cancel");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entryVisibilityFollowsKnowledge(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ResearchAPI research = ArcanaAPI.get().research();
        ResearchEntry theory = entry("aspect_theory");
        ResearchEntry crafting = entry("arcane_crafting");

        check(helper, research.isVisible(player, theory), "root entry visible at start");
        check(helper, !research.isUnlocked(player, theory), "root entry locked at start");
        check(helper, !research.isVisible(player, crafting), "hidden child invisible at start");

        knowledge().unlock(player, get("aspect_theory"));
        check(helper, research.isUnlocked(player, theory), "root entry unlocked");
        check(helper, research.isAvailable(player, crafting), "child available once parent unlocked");
        check(helper, research.isVisible(player, crafting), "hidden child visible once available");
        check(helper, !research.isUnlocked(player, crafting), "child still locked");
        List<ResearchEntry> visible = research.getVisibleEntries(player, theory.arcanumTab());
        check(helper, visible.containsAll(List.of(crafting, theory)), "visible entries include both: " + visible);
        helper.succeed();
    }
}
