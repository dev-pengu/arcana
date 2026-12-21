package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.AspectTextures;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.common.research.ResearchPoints;
import io.pengudev.arcana.event.AspectDiscoveredEvent;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.server.research.ResearchPointsManager;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class DiscoveryGameTests {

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
        if (!expected.equals(actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    @GameTest(template = "empty")
    public static void primalsAreKnownFromTheStart(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (Aspect primal : List.of(AIR, CHAOS, FIRE, EARTH, ORDER, WATER)) {
            check(helper, points().isDiscovered(player, primal), primal.id() + " known");
        }
        check(helper, !points().isDiscovered(player, ICE), "ice isn't known yet");
        checkEquals(helper, 6, points().getDiscovered(player).size(), "only the primals");
        check(helper, !points().forgetDiscovery(player, FIRE), "primals can't be forgotten");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gainingPointsDiscovers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<Aspect> announced = new ArrayList<>();
        Consumer<AspectDiscoveredEvent> listener = event -> {
            if (event.getEntity() == player) {
                announced.add(event.getAspect());
            }
        };
        MinecraftForge.EVENT_BUS.addListener(listener);
        try {
            points().addPoints(player, ICE, 2);
            check(helper, points().isDiscovered(player, ICE), "points discover");
            points().addPoints(player, ICE, 1);
            checkEquals(helper, List.<Aspect>of(ICE), announced, "announced once");

            points().addPoints(player, FIRE, 5);
            points().addPoints(player, CHAOS, 5);
            points().combine(player, FIRE, AIR, 1);
            check(helper, !points().isDiscovered(player, LIGHT), "a failed combine discovers nothing");
            points().addPoints(player, AIR, 5);
            points().combine(player, FIRE, AIR, 1);
            check(helper, points().isDiscovered(player, LIGHT), "combining discovers");

            points().removePoints(player, ICE, 3);
            check(helper, points().isDiscovered(player, ICE), "spending points doesn't undiscover");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        helper.succeed();
    }

    /** Discovers every aspect for the player, parts before what they make. */
    public static void discoverEverything(ServerPlayer player) {
        boolean more = true;
        while (more) {
            more = false;
            for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
                more |= points().discover(player, aspect);
            }
        }
    }

    /** The first combination with a part that is itself a combination, so it can't be discovered at first. */
    private static CombinationAspect deepCombination() {
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (aspect instanceof CombinationAspect combination &&
                    (combination.parts().left().get() instanceof CombinationAspect ||
                            combination.parts().right().get() instanceof CombinationAspect)) {
                return combination;
            }
        }
        throw new IllegalStateException("no combination of combinations");
    }

    @GameTest(template = "empty")
    public static void partsMustBeKnownFirst(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CombinationAspect deep = deepCombination();
        Aspect left = deep.parts().left().get();
        Aspect right = deep.parts().right().get();
        check(helper, !points().canDiscover(player, deep), "can't discover " + deep.id() + " yet");
        check(helper, !points().discover(player, deep), "discovering it fails");

        points().addPoints(player, deep, 3);
        check(helper, !points().isDiscovered(player, deep), "points don't discover it without its parts");
        checkEquals(helper, 3, points().getPoints(player, deep), "but are kept");

        discoverEverything(player);
        check(helper, points().isDiscovered(player, left) && points().isDiscovered(player, right), "parts known");
        check(helper, points().isDiscovered(player, deep), "then it is discovered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heldPointsDiscoverWhenPartsAreLearned(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CombinationAspect deep = deepCombination();
        points().addPoints(player, deep, 2);
        // learn everything else, never discovering it directly: the last of its parts discovers it
        boolean more = true;
        while (more) {
            more = false;
            for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
                if (aspect != deep && !points().isDiscovered(player, aspect)) {
                    more |= points().discover(player, aspect);
                }
            }
        }
        check(helper, points().isDiscovered(player, deep), "discovered as soon as its parts are");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanLackingKnowledgeFails(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ScanTarget diamond = ScanTarget.of(Items.DIAMOND);
        boolean lacking = ArcanaAPI.get().scanning().getPoints(diamond).stacks().stream()
                .anyMatch(stack -> !points().canDiscover(player, stack.getAspect()));
        check(helper, lacking, "diamonds have an aspect a new player can't discover");

        checkEquals(helper, Outcome.LACKING_KNOWLEDGE, ArcanaAPI.get().scanning().scan(player, diamond).outcome(),
                "scan fails");
        check(helper, !ArcanaAPI.get().scanning().hasScanned(player, diamond), "not recorded");
        check(helper, points().getAllPoints(player).isEmpty(), "no points given");

        discoverEverything(player);
        checkEquals(helper, Outcome.SCANNED, ArcanaAPI.get().scanning().scan(player, diamond).outcome(),
                "scans once known");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanningDiscovers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ScanTarget diamond = ScanTarget.of(Items.DIAMOND);
        // know the parts of every aspect of a diamond, but none of the aspects themselves
        AspectList aspects = ArcanaAPI.get().scanning().getPoints(diamond);
        discoverEverything(player);
        for (AspectStack stack : aspects) {
            points().forgetDiscovery(player, stack.getAspect());
        }
        checkEquals(helper, Outcome.SCANNED, ArcanaAPI.get().scanning().scan(player, diamond).outcome(), "scanned");
        for (AspectStack stack : aspects) {
            check(helper, points().isDiscovered(player, stack.getAspect()), stack.getAspect().id() + " discovered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void discoverAndForget(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        check(helper, points().discover(player, ICE), "discovered");
        check(helper, !points().discover(player, ICE), "not twice");
        checkEquals(helper, 0, points().getPoints(player, ICE), "with no points");
        check(helper, points().forgetDiscovery(player, ICE), "forgotten");
        check(helper, !points().isDiscovered(player, ICE), "unknown again");
        points().discover(player, ICE);
        points().discover(player, LIGHT);
        checkEquals(helper, 2, points().forgetAllDiscoveries(player), "forgot both");
        checkEquals(helper, 6, points().getDiscovered(player).size(), "the primals stay");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void discoverEverything(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        points().discover(player, ICE);
        int total = 0;
        for (Aspect ignored : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            total++;
        }
        List<Aspect> found = ResearchPointsManager.discoverEverything(player);
        checkEquals(helper, total - 7, found.size(), "all but the primals and ice");
        checkEquals(helper, total, points().getDiscovered(player).size(), "every aspect known");
        check(helper, ResearchPointsManager.discoverEverything(player).isEmpty(), "nothing left the second time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void addPointsToDiscovered(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        points().discover(player, ICE);
        ResearchPointsManager.add(player, FIRE, 3);
        checkEquals(helper, 7, ResearchPointsManager.addToDiscovered(player, 5), "the primals and ice");
        checkEquals(helper, 8, points().getPoints(player, FIRE), "added to what was there");
        checkEquals(helper, 5, points().getPoints(player, ICE), "ice too");
        checkEquals(helper, 0, points().getPoints(player, LIGHT), "not undiscovered aspects");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void discoveriesSaveAndLoad(GameTestHelper helper) {
        ResearchPoints saved = new ResearchPoints();
        saved.discover(ICE.id());
        saved.set(LIGHT.id(), 3);
        CompoundTag tag = new CompoundTag();
        saved.save(tag);
        ResearchPoints loaded = new ResearchPoints();
        loaded.load(tag);
        check(helper, loaded.hasDiscovered(ICE.id()), "ice kept");
        checkEquals(helper, 3, loaded.get(LIGHT.id()), "points kept");
        check(helper, !new ResearchPoints().hasDiscovered(ICE.id()), "nothing by default");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyAspectsTexturesExist(GameTestHelper helper) {
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            AspectTextures textures = aspect.textures();
            check(helper, textures != null, aspect.id() + " has textures");
            List<ResourceLocation> all = new ArrayList<>(List.of(textures.icon(), textures.paper()));
            if (textures.visMeter() != null) {
                all.add(textures.visMeter());
            }
            for (ResourceLocation texture : all) {
                String path = "/assets/" + texture.getNamespace() + "/" + texture.getPath();
                check(helper, DiscoveryGameTests.class.getResource(path) != null, aspect.id() + ": missing " + path);
            }
        }
        for (Aspect primal : List.of(AIR, CHAOS, FIRE, EARTH, ORDER, WATER)) {
            check(helper, ((io.pengudev.arcana.aspect.PrimalAspect) primal).visMeterTexture() != null,
                    primal.id() + " has a vis meter bar");
        }
        helper.succeed();
    }
}
