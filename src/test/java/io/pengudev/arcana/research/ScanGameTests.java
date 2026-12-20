package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.aspect.AspectEntry;
import io.pengudev.arcana.common.aspect.AspectFiles;
import io.pengudev.arcana.common.aspect.TagAspects;
import io.pengudev.arcana.common.aspect.block.BlockAspects;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.common.research.trigger.ScanTrigger;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/** Checks scanning, scan points, entity aspects, and knowledge triggers. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ScanGameTests {

    /** A new player who has scanned nothing; a fake player, as in {@link KnowledgeGameTests}. */
    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    /** A player who has discovered every aspect, so no scan lacks knowledge. */
    private static ServerPlayer knowingPlayer(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DiscoveryGameTests.discoverEverything(player);
        return player;
    }

    private static ScanAPI scanning() {
        return ArcanaAPI.get().scanning();
    }

    private static KnowledgeAPI knowledge() {
        return ArcanaAPI.get().knowledge();
    }

    private static Knowledge knowledge(String path) {
        return Objects.requireNonNull(knowledge().get(Constants.resource(path)), "missing sample knowledge " + path);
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
    public static void scanGivesPointsOnce(GameTestHelper helper) {
        ServerPlayer player = knowingPlayer(helper);
        ScanTarget diamond = ScanTarget.of(Items.DIAMOND);
        AspectList expected = scanning().getPoints(diamond);
        check(helper, !expected.isEmpty(), "diamonds have aspects");

        ScanResult first = scanning().scan(player, diamond);
        checkEquals(helper, Outcome.SCANNED, first.outcome(), "first scan");
        checkEquals(helper, expected, first.points(), "points given");
        for (AspectStack stack : expected) {
            checkEquals(helper, (int) stack.getAmount(),
                    ArcanaAPI.get().researchPoints().getPoints(player, stack.getAspect()), "points of " + stack);
        }
        check(helper, scanning().hasScanned(player, diamond), "recorded");

        checkEquals(helper, Outcome.ALREADY_SCANNED, scanning().scan(player, diamond).outcome(), "second scan");
        check(helper, scanning().forget(player, diamond), "forgotten");
        checkEquals(helper, Outcome.SCANNED, scanning().scan(player, diamond).outcome(), "scan after forgetting");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void targets(GameTestHelper helper) {
        checkEquals(helper, ScanTarget.of(Items.STONE), ScanTarget.of(Blocks.STONE), "a block scans as its item");
        checkEquals(helper, new ScanTarget(ScanTarget.Type.BLOCK, new ResourceLocation("fire")),
                ScanTarget.of(Blocks.FIRE), "a block with no item");
        checkEquals(helper, AspectList.EMPTY, scanning().getPoints(ScanTarget.of(Blocks.MOVING_PISTON)),
                "a block with no item and no entry has none");
        ScanTarget zombie = ScanTarget.of(EntityType.ZOMBIE);
        checkEquals(helper, "entity:minecraft:zombie", zombie.toString(), "string form");
        checkEquals(helper, zombie, ScanTarget.parse(zombie.toString()), "parsed back");
        check(helper, ScanTarget.parse("nonsense") == null, "not a target");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityPointsFromDatapack(GameTestHelper helper) {
        checkEquals(helper, AspectList.of(new AspectStack(UNDEAD, 3), new AspectStack(FLESH, 2),
                new AspectStack(HUMAN, 1)), scanning().getPoints(ScanTarget.of(EntityType.ZOMBIE)), "own entry");
        checkEquals(helper, AspectList.of(new AspectStack(UNDEAD, 3), new AspectStack(DEATH, 2)),
                scanning().getPoints(ScanTarget.of(EntityType.SKELETON)), "from the skeletons tag");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockPointsFromDatapack(GameTestHelper helper) {
        ScanTarget portal = ScanTarget.of(Blocks.NETHER_PORTAL);
        checkEquals(helper, ScanTarget.Type.BLOCK, portal.type(), "a block with no item is a block target");
        checkEquals(helper, AspectList.of(new AspectStack(NETHER, 4), new AspectStack(JOURNEY, 2),
                new AspectStack(MANA, 1)), scanning().getPoints(portal), "own entry");
        checkEquals(helper, AspectList.of(new AspectStack(FIRE, 4)), scanning().getPoints(ScanTarget.of(Blocks.FIRE)),
                "from the fire tag");
        checkEquals(helper, AspectList.of(new AspectStack(FIRE, 3), new AspectStack(SPIRIT, 2)),
                scanning().getPoints(ScanTarget.of(Blocks.SOUL_FIRE)), "own entry replaces the fire tag");
        check(helper, BlockAspects.hasItemForm(Blocks.STONE), "stone has an item form");
        check(helper, BlockAspects.get(Blocks.STONE).isEmpty(), "blocks with items get no block aspects");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fractionalAspectFilesRoundUp(GameTestHelper helper) {
        JsonElement file = JsonParser.parseString("{\"entries\": {\"minecraft:zombie\": " +
                "[{\"aspect\": \"arcana:undead\", \"amount\": 0.5}, {\"aspect\": \"arcana:flesh\", \"amount\": 2}]}}");
        Map<String, AspectEntry> entries = AspectFiles.merge(Map.of(Constants.resource("test"), List.of(file)),
                "test aspect");
        checkEquals(helper, AspectList.of(new AspectStack(UNDEAD, 1), new AspectStack(FLESH, 2)),
                entries.get("minecraft:zombie").aspects(), "rounded entry");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aspectEntriesReadPriorities(GameTestHelper helper) {
        JsonElement file = JsonParser.parseString("{\"entries\": {" +
                "\"#minecraft:flowers\": [{\"aspect\": \"arcana:undead\", \"amount\": 2}]," +
                "\"#minecraft:tall_flowers\": {\"priority\": 10, \"aspects\": [{\"aspect\": \"arcana:flesh\", \"amount\": 4}]}," +
                "\"#minecraft:small_flowers\": {\"aspects\": [{\"aspect\": \"arcana:flesh\", \"amount\": 1}]}}}");
        Map<String, AspectEntry> entries = AspectFiles.merge(Map.of(Constants.resource("test"), List.of(file)),
                "test aspect");
        checkEquals(helper, AspectEntry.DEFAULT_PRIORITY, entries.get("#minecraft:flowers").priority(), "plain list");
        checkEquals(helper, 10, entries.get("#minecraft:tall_flowers").priority(), "object with priority");
        checkEquals(helper, AspectList.of(new AspectStack(FLESH, 4)), entries.get("#minecraft:tall_flowers").aspects(),
                "object's aspects");
        checkEquals(helper, AspectEntry.DEFAULT_PRIORITY, entries.get("#minecraft:small_flowers").priority(),
                "object without priority");
        checkEquals(helper, true, AspectEntry.CODEC.encodeStart(JsonOps.INSTANCE, entries.get("#minecraft:flowers"))
                .result().orElseThrow().isJsonArray(), "default priority written as a plain list");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void highestTagPriorityWinsAndTiesAdd(GameTestHelper helper) {
        AspectEntry low = new AspectEntry(AspectList.of(new AspectStack(UNDEAD, 2)), 0);
        AspectEntry high = new AspectEntry(AspectList.of(new AspectStack(FLESH, 4)), 10);
        AspectEntry alsoHigh = new AspectEntry(AspectList.of(new AspectStack(DEATH, 1)), 10);

        TagAspects<String> oneWinner = new TagAspects<>();
        oneWinner.accept("flowers", low);
        oneWinner.accept("tall_flowers", high);
        checkEquals(helper, high.aspects(), oneWinner.aspects(), "higher priority wins");
        checkEquals(helper, "tall_flowers", oneWinner.tag(), "winning tag");

        TagAspects<String> highFirst = new TagAspects<>();
        highFirst.accept("tall_flowers", high);
        highFirst.accept("flowers", low);
        checkEquals(helper, high.aspects(), highFirst.aspects(), "order doesn't matter");

        TagAspects<String> tied = new TagAspects<>();
        tied.accept("flowers", low);
        tied.accept("tall_flowers", high);
        tied.accept("other", alsoHigh);
        checkEquals(helper, high.aspects().add(alsoHigh.aspects()), tied.aspects(), "ties add");
        check(helper, tied.tag() == null, "no single tag when tied");

        check(helper, !new TagAspects<String>().matched(), "nothing matched");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanTriggersMatch(GameTestHelper helper) {
        check(helper, ScanTrigger.block(Blocks.STONE).matches(ScanTarget.of(Blocks.STONE)),
                "a block trigger is met by its item");
        check(helper, ScanTrigger.tag(ScanTarget.Type.ITEM, new ResourceLocation("logs"))
                .matches(ScanTarget.of(Items.OAK_LOG)), "an item tag");
        check(helper, ScanTrigger.tag(ScanTarget.Type.ENTITY, new ResourceLocation("skeletons"))
                .matches(ScanTarget.of(EntityType.STRAY)), "an entity tag");
        check(helper, !ScanTrigger.item(Items.DIAMOND).matches(ScanTarget.of(Items.EMERALD)), "another item");
        check(helper, !ScanTrigger.entity(EntityType.ZOMBIE).matches(ScanTarget.of(Items.ZOMBIE_HEAD)),
                "an item isn't an entity");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanTriggerDescriptions(GameTestHelper helper) {
        checkDescription(helper, ScanTrigger.item(Items.AMETHYST_SHARD), "arcana.scanner.trigger_scan",
                Items.AMETHYST_SHARD.getDescription());
        checkDescription(helper, ScanTrigger.entity(EntityType.ZOMBIE), "arcana.scanner.trigger_scan",
                EntityType.ZOMBIE.getDescription());
        checkDescription(helper, ScanTrigger.tag(ScanTarget.Type.ITEM, new ResourceLocation("logs")),
                "arcana.scanner.trigger_scan_tag", null);
        check(helper, ScanTrigger.tag(ScanTarget.Type.ITEM, Constants.resource("empty_tag")).description() == null,
                "an empty tag has nothing to name");
        helper.succeed();
    }

    /** Checks a description's translation key and, if given, the name it shows. */
    private static void checkDescription(GameTestHelper helper, ScanTrigger trigger, String key,
                                         @Nullable Component name) {
        Component description = trigger.description();
        check(helper, description != null && description.getContents() instanceof TranslatableContents,
                "a translated description for " + trigger);
        TranslatableContents contents = (TranslatableContents) description.getContents();
        checkEquals(helper, key, contents.getKey(), "description key for " + trigger);
        if (name != null) {
            checkEquals(helper, name, contents.getArgs()[0], "the name in " + trigger);
        }
    }

    /** {@code arcana:strange_ores} is research knowledge needing aspect theory and a scanned amethyst shard. */
    @GameTest(template = "empty")
    public static void triggerGatesUnlocking(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Knowledge ores = knowledge("strange_ores");
        knowledge().forceUnlock(player, knowledge("aspect_theory"));

        check(helper, !knowledge().isTriggerMet(player, ores), "not met yet");
        check(helper, !knowledge().canUnlock(player, ores), "can't unlock yet");
        checkEquals(helper, UnlockResult.TRIGGER_NOT_MET, knowledge().unlock(player, ores), "unlock before scanning");

        scanning().scan(player, ScanTarget.of(Items.AMETHYST_SHARD));
        check(helper, knowledge().isTriggerMet(player, ores), "met after scanning");
        check(helper, !knowledge().hasUnlocked(player, ores), "research knowledge isn't unlocked by the scan");
        checkEquals(helper, UnlockResult.UNLOCKED, knowledge().unlock(player, ores), "unlock after scanning");
        helper.succeed();
    }

    /** {@code arcana:glowing_dust} is automatic knowledge needing aspect theory and scanned glowstone dust. */
    @GameTest(template = "empty")
    public static void automaticTriggerUnlocks(GameTestHelper helper) {
        Knowledge dust = knowledge("glowing_dust");
        Knowledge theory = knowledge("aspect_theory");

        ServerPlayer scannedFirst = player(helper);
        scanning().scan(scannedFirst, ScanTarget.of(Items.GLOWSTONE_DUST));
        check(helper, !knowledge().hasUnlocked(scannedFirst, dust), "waits for its prerequisite");
        knowledge().forceUnlock(scannedFirst, theory);
        check(helper, knowledge().hasUnlocked(scannedFirst, dust), "unlocked with its prerequisite");

        ServerPlayer theoryFirst = player(helper);
        knowledge().forceUnlock(theoryFirst, theory);
        check(helper, !knowledge().hasUnlocked(theoryFirst, dust), "waits for its trigger");
        scanning().scan(theoryFirst, ScanTarget.of(Items.GLOWSTONE_DUST));
        check(helper, knowledge().hasUnlocked(theoryFirst, dust), "unlocked by the scan");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scanningPlayers(GameTestHelper helper) {
        ServerPlayer scanner = knowingPlayer(helper);
        ServerPlayer other = player(helper);
        ScanTarget target = ScanTarget.of(other);
        checkEquals(helper, ScanTarget.Type.PLAYER, target.type(), "a player is a player target");
        checkEquals(helper, other.getUUID(), target.playerId(), "the player's id");
        checkEquals(helper, target, ScanTarget.parse("player:" + other.getUUID()), "parsed from its string form");
        checkEquals(helper, Outcome.NOT_SCANNABLE, scanning().scan(scanner, ScanTarget.of(scanner)).outcome(),
                "scanning yourself");

        ScanResult result = scanning().scan(scanner, target);
        checkEquals(helper, Outcome.SCANNED, result.outcome(), "scanning another player");
        AspectList points = result.points();
        checkEquals(helper, 3, points.size(), "human and two random aspects");
        for (AspectStack stack : points) {
            if (stack.getAspect() == HUMAN) {
                checkEquals(helper, 2, (int) stack.getAmount(), "human points");
            } else {
                check(helper, stack.getAmount() >= 2 && stack.getAmount() <= 4, "random points 2 to 4: " + stack);
                check(helper, !(stack.getAspect() instanceof PrimalAspect), "random aspects aren't primal: " + stack);
            }
        }
        check(helper, ScanTrigger.entity(EntityType.PLAYER).matches(target), "an entity trigger for players");
        checkEquals(helper, Outcome.SCANNED, scanning().scan(scanner, ScanTarget.of(player(helper))).outcome(),
                "a different player is a new scan");
        helper.succeed();
    }

    /** {@code arcana:primal_aspects} is automatic knowledge needing only aspect theory. */
    @GameTest(template = "empty")
    public static void automaticUnlocksWithPrerequisites(GameTestHelper helper) {
        Knowledge primals = knowledge("primal_aspects");
        Knowledge theory = knowledge("aspect_theory");

        ServerPlayer player = player(helper);
        check(helper, !knowledge().hasUnlocked(player, primals), "waits for its prerequisite");
        checkEquals(helper, UnlockResult.UNLOCKED, knowledge().unlock(player, theory), "unlock the prerequisite");
        check(helper, knowledge().hasUnlocked(player, primals), "unlocked with its prerequisite");

        ServerPlayer forced = player(helper);
        knowledge().forceUnlock(forced, theory);
        check(helper, knowledge().hasUnlocked(forced, primals), "unlocked when the prerequisite is forced");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scansSaveAndLoad(GameTestHelper helper) {
        PlayerScans saved = new PlayerScans();
        saved.add(ScanTarget.of(Items.DIAMOND));
        saved.add(ScanTarget.of(EntityType.ZOMBIE));
        saved.add(ScanTarget.ofPlayer(UUID.randomUUID()));
        saved.add(new ScanTarget(ScanTarget.Type.ITEM, Constants.resource("removed_addon_item")));
        CompoundTag tag = new CompoundTag();
        saved.save(tag);

        PlayerScans loaded = new PlayerScans();
        loaded.load(tag);
        checkEquals(helper, List.copyOf(saved.all()), List.copyOf(loaded.all()), "loaded scans, in order");
        helper.succeed();
    }
}
