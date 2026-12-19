package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.research.KnowledgeImpl;
import io.pengudev.arcana.common.research.ResearchPoints;
import io.pengudev.arcana.event.KnowledgeEvent;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.module.ResearchPointsAPI.CombineResult;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Checks earning, spending, combining and saving research points, rounding knowledge costs, and
 * buying purchase knowledge.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ResearchPointsGameTests {

    /** A new player with no points; a fake player, as in {@link KnowledgeGameTests}. */
    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static ResearchPointsAPI points() {
        return ArcanaAPI.get().researchPoints();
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
    public static void addRemoveAndSet(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        checkEquals(helper, 0, points().getPoints(player, FIRE), "new player");

        checkEquals(helper, 5, points().addPoints(player, FIRE, 5), "after adding 5");
        checkEquals(helper, 8, points().addPoints(player, FIRE, 3), "after adding 3");
        checkEquals(helper, 8, points().addPoints(player, FIRE, -2), "adding a negative amount");

        checkEquals(helper, 3, points().removePoints(player, FIRE, 3), "taken");
        checkEquals(helper, 5, points().removePoints(player, FIRE, 10), "taken past zero");
        checkEquals(helper, 0, points().getPoints(player, FIRE), "after removing everything");

        points().setPoints(player, ORDER, 7);
        checkEquals(helper, Map.of(ORDER, 7), points().getAllPoints(player), "after setting");
        points().setPoints(player, ORDER, -1);
        check(helper, points().getAllPoints(player).isEmpty(), "setting below zero clears it");

        checkEquals(helper, Integer.MAX_VALUE, points().addPoints(player, AIR, Integer.MAX_VALUE), "max");
        checkEquals(helper, Integer.MAX_VALUE, points().addPoints(player, AIR, 5), "no overflow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spendTakesAllOrNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        points().addPoints(player, FIRE, 4);
        points().addPoints(player, CRYSTAL, 1);
        AspectList cost = AspectList.of(new AspectStack(FIRE, 3), new AspectStack(CRYSTAL, 2));

        check(helper, !points().canAfford(player, cost), "can afford with too little crystal");
        check(helper, !points().spend(player, cost), "spent with too little crystal");
        checkEquals(helper, 4, points().getPoints(player, FIRE), "fire after a failed spend");

        points().addPoints(player, CRYSTAL, 1);
        check(helper, points().spend(player, cost), "spend with enough");
        checkEquals(helper, Map.of(FIRE, 1), points().getAllPoints(player), "after spending");

        check(helper, points().spend(player, AspectList.EMPTY), "an empty cost is free");
        try {
            points().spend(player, AspectList.of(new AspectStack(FIRE, 0.5F)));
            helper.fail("a fractional cost was accepted");
        } catch (IllegalArgumentException expected) {
            // points are whole
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void addManyAndReset(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        points().addPoints(player, AspectList.of(new AspectStack(FIRE, 2), new AspectStack(AIR, 0)));
        checkEquals(helper, Map.of(FIRE, 2), points().getAllPoints(player), "after adding several");

        checkEquals(helper, 1, points().resetPoints(player), "aspects reset");
        check(helper, points().getAllPoints(player).isEmpty(), "after reset");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void combineSpendsBothParts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        points().addPoints(player, AspectList.of(new AspectStack(ORDER, 3), new AspectStack(EARTH, 2)));

        checkEquals(helper, CombineResult.CANNOT_AFFORD, points().combine(player, EARTH, ORDER, 3), "too many");
        checkEquals(helper, CombineResult.COMBINED, points().combine(player, EARTH, ORDER, 2), "parts reversed");
        checkEquals(helper, Map.of(ORDER, 1, CRYSTAL, 2), points().getAllPoints(player), "after combining");

        checkEquals(helper, CombineResult.NO_COMBINATION, points().combine(player, ORDER, ORDER, 1), "no combination");
        checkEquals(helper, CombineResult.INVALID_COUNT, points().combine(player, ORDER, EARTH, 0), "zero count");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void startingPointsAreGivenOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        check(helper, points().giveStartingPoints(player), "first time");
        Map<Aspect, Integer> primals = Map.of(AIR, 20, CHAOS, 20, FIRE, 20, EARTH, 20, ORDER, 20, WATER, 20);
        checkEquals(helper, primals, points().getAllPoints(player), "starting points");

        points().resetPoints(player);
        check(helper, !points().giveStartingPoints(player), "again after a reset");
        check(helper, points().getAllPoints(player).isEmpty(), "nothing given again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fractionalKnowledgeCostsRoundUp(GameTestHelper helper) {
        JsonObject json = JsonParser.parseString("{\"aspects\": [{\"aspect\": \"arcana:fire\", \"amount\": 1.5}, " +
                "{\"aspect\": \"arcana:order\", \"amount\": 2}]}").getAsJsonObject();
        AspectList cost = KnowledgeImpl.Unlinked.read(Constants.resource("fractional"), json).aspects();
        checkEquals(helper, AspectList.of(new AspectStack(FIRE, 2), new AspectStack(ORDER, 2)), cost, "rounded cost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pointsSaveAndLoad(GameTestHelper helper) {
        ResearchPoints saved = new ResearchPoints();
        saved.set(FIRE.id(), 3);
        saved.set(Constants.resource("removed_addon_aspect"), 9);
        CompoundTag tag = new CompoundTag();
        saved.save(tag);

        ResearchPoints loaded = new ResearchPoints();
        loaded.load(tag);
        checkEquals(helper, saved.all(), loaded.all(), "loaded points, including an unknown aspect");
        helper.succeed();
    }

    private static Knowledge knowledge(String path) {
        return Objects.requireNonNull(ArcanaAPI.get().knowledge().get(Constants.resource(path)),
                "missing sample knowledge " + path);
    }

    /** {@code arcana:elemental_attunement} is purchase knowledge needing aspect theory, costing 2 of four primals. */
    @GameTest(template = "empty")
    public static void purchaseSpendsPointsAndUnlocks(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        KnowledgeAPI api = ArcanaAPI.get().knowledge();
        Knowledge theory = knowledge("aspect_theory");
        Knowledge attunement = knowledge("elemental_attunement");

        checkEquals(helper, UnlockResult.NOT_PURCHASABLE, api.purchase(player, theory), "research knowledge");
        points().addPoints(player, attunement.aspects());
        checkEquals(helper, UnlockResult.MISSING_PREREQUISITES, api.purchase(player, attunement), "no prerequisite");

        api.forceUnlock(player, theory);
        points().removePoints(player, FIRE, 1);
        checkEquals(helper, UnlockResult.CANNOT_AFFORD, api.purchase(player, attunement), "one fire short");

        points().addPoints(player, FIRE, 1);
        Consumer<KnowledgeEvent.Unlock> cancel = event -> {
            if (event.getEntity() == player) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(cancel);
        try {
            checkEquals(helper, UnlockResult.CANCELLED, api.purchase(player, attunement), "cancelled");
            check(helper, points().canAfford(player, attunement.aspects()), "points kept after a cancel");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }

        checkEquals(helper, UnlockResult.UNLOCKED, api.purchase(player, attunement), "purchase");
        check(helper, api.hasUnlocked(player, attunement), "unlocked after purchase");
        check(helper, points().getAllPoints(player).isEmpty(), "points spent");
        checkEquals(helper, UnlockResult.ALREADY_UNLOCKED, api.purchase(player, attunement), "again");
        helper.succeed();
    }
}
