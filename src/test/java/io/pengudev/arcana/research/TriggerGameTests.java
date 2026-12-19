package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.trigger.AdvancementTrigger;
import io.pengudev.arcana.common.research.trigger.AllOfTrigger;
import io.pengudev.arcana.common.research.trigger.AnyOfTrigger;
import io.pengudev.arcana.common.research.trigger.CraftProgress;
import io.pengudev.arcana.common.research.trigger.CraftTrigger;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.common.research.trigger.PlayerCrafts;
import io.pengudev.arcana.common.research.trigger.ScanTrigger;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.server.research.KnowledgeSavedData;

import net.minecraft.advancements.Advancement;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The {@code arcana:advancement}, {@code arcana:all_of} and {@code arcana:any_of} trigger types. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class TriggerGameTests {

    private static final ResourceLocation ENTER_NETHER = new ResourceLocation("story/enter_the_nether");
    private static final ResourceLocation FIND_FORTRESS = new ResourceLocation("nether/find_fortress");

    /**
     * A new player who can earn advancements: Forge never awards them to fake players, so this is a
     * plain player with no connection, which nothing tries to send packets to.
     */
    private static ServerPlayer player(GameTestHelper helper) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static KnowledgeAPI knowledge() {
        return ArcanaAPI.get().knowledge();
    }

    private static Knowledge knowledge(String path) {
        return Objects.requireNonNull(knowledge().get(Constants.resource(path)), "missing sample knowledge " + path);
    }

    /** Gives the player an advancement by meeting all its criteria, as {@code /advancement grant} does. */
    private static void award(ServerPlayer player, ResourceLocation id) {
        Advancement advancement = Objects.requireNonNull(player.server.getAdvancements().getAdvancement(id),
                "missing advancement " + id);
        for (String criterion : advancement.getCriteria().keySet()) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static KnowledgeTrigger roundTrip(KnowledgeTrigger trigger) {
        return KnowledgeTriggers.read(JsonParser.parseString(trigger.serialize().toString()).getAsJsonObject());
    }

    @GameTest(template = "empty")
    public static void triggersReadWhatTheyWrite(GameTestHelper helper) {
        KnowledgeTrigger advancement = new AdvancementTrigger(ENTER_NETHER);
        KnowledgeTrigger nested = AnyOfTrigger.of(advancement,
                AllOfTrigger.of(ScanTrigger.item(Items.BLAZE_ROD), new AdvancementTrigger(FIND_FORTRESS)));
        checkEquals(helper, advancement, roundTrip(advancement), "an advancement trigger");
        checkEquals(helper, nested, roundTrip(nested), "nested any_of and all_of");

        boolean threw = false;
        try {
            KnowledgeTriggers.read(JsonParser.parseString("{\"type\": \"arcana:all_of\", \"triggers\": []}")
                    .getAsJsonObject());
        } catch (JsonParseException e) {
            threw = true;
        }
        check(helper, threw, "an all_of with no triggers is refused");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancementTriggerMetOnceEarned(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        AdvancementTrigger trigger = new AdvancementTrigger(ENTER_NETHER);
        check(helper, !trigger.isMet(player), "not met before earning it");
        award(player, ENTER_NETHER);
        check(helper, trigger.isMet(player), "met once earned");
        check(helper, !new AdvancementTrigger(Constants.resource("no_such_advancement")).isMet(player),
                "an advancement that doesn't exist is never met");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void combinedTriggers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        AdvancementTrigger nether = new AdvancementTrigger(ENTER_NETHER);
        AdvancementTrigger fortress = new AdvancementTrigger(FIND_FORTRESS);
        AllOfTrigger both = AllOfTrigger.of(nether, fortress);
        AnyOfTrigger either = AnyOfTrigger.of(nether, fortress);

        check(helper, !both.isMet(player) && !either.isMet(player), "neither met at first");
        award(player, ENTER_NETHER);
        check(helper, !both.isMet(player), "all_of waits for both");
        check(helper, either.isMet(player), "any_of is met by one");
        check(helper, !KnowledgeTriggers.isMetWithout(either, player, ENTER_NETHER),
                "any_of wasn't met before the advancement that met it");
        award(player, FIND_FORTRESS);
        check(helper, both.isMet(player), "all_of met by both");
        check(helper, KnowledgeTriggers.isMetWithout(either, player, FIND_FORTRESS),
                "any_of was already met before the second advancement");

        checkEquals(helper, List.of(nether, fortress, nether), AllOfTrigger.of(both, nether).parts(),
                "nested all_of lists its parts flat");
        checkEquals(helper, List.of(either), either.parts(), "any_of is listed as one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void triggerDescriptions(GameTestHelper helper) {
        AdvancementTrigger nether = new AdvancementTrigger(ENTER_NETHER);
        Component description = nether.description();
        checkKey(helper, description, "arcana.trigger.advancement", "an advancement");
        Advancement advancement = helper.getLevel().getServer().getAdvancements().getAdvancement(ENTER_NETHER);
        checkEquals(helper, advancement.getDisplay().getTitle(),
                ((TranslatableContents) description.getContents()).getArgs()[0], "the advancement's title");

        check(helper, new AdvancementTrigger(new ResourceLocation("recipes/decorations/crafting_table"))
                .description() == null, "no description for an advancement with no display");
        check(helper, new AdvancementTrigger(Constants.resource("no_such_advancement")).description() == null,
                "no description for an advancement that doesn't exist");

        checkKey(helper, AnyOfTrigger.of(nether, ScanTrigger.item(Items.BLAZE_ROD)).description(),
                "arcana.trigger.or", "any_of");
        checkKey(helper, AllOfTrigger.of(nether, ScanTrigger.item(Items.BLAZE_ROD)).description(),
                "arcana.trigger.and", "all_of");
        checkKey(helper, AnyOfTrigger.of(nether, new AdvancementTrigger(Constants.resource("no_such_advancement")))
                .description(), "arcana.trigger.advancement", "any_of leaves out a part with no description");
        helper.succeed();
    }

    private static void checkKey(GameTestHelper helper, Component description, String key, String what) {
        check(helper, description != null && description.getContents() instanceof TranslatableContents,
                "a translated description for " + what);
        checkEquals(helper, key, ((TranslatableContents) description.getContents()).getKey(), "key for " + what);
    }

    /**
     * {@code arcana:nether_heat} is automatic knowledge needing aspect theory and either entering the
     * Nether or scanning a blaze rod.
     */
    @GameTest(template = "empty")
    public static void earningAnAdvancementUnlocks(GameTestHelper helper) {
        Knowledge heat = knowledge("nether_heat");
        check(helper, KnowledgeTriggers.advancements(ResearchData.server().knowledge().values())
                .contains(ENTER_NETHER), "the sample's advancement is among those triggers name");

        ServerPlayer player = player(helper);
        knowledge().forceUnlock(player, knowledge("aspect_theory"));
        check(helper, !knowledge().hasUnlocked(player, heat), "waits for its trigger");
        award(player, ENTER_NETHER);
        check(helper, knowledge().hasUnlocked(player, heat), "unlocked by earning the advancement");

        ServerPlayer earnedFirst = player(helper);
        award(earnedFirst, ENTER_NETHER);
        check(helper, !knowledge().hasUnlocked(earnedFirst, heat), "waits for its prerequisite");
        knowledge().forceUnlock(earnedFirst, knowledge("aspect_theory"));
        check(helper, knowledge().hasUnlocked(earnedFirst, heat), "unlocked with its prerequisite");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftTriggersMatch(GameTestHelper helper) {
        check(helper, CraftTrigger.item(Items.CRAFTING_TABLE).matches(new ResourceLocation("crafting_table")),
                "the item itself");
        check(helper, !CraftTrigger.item(Items.CRAFTING_TABLE).matches(new ResourceLocation("chest")),
                "another item");
        check(helper, CraftTrigger.tag(new ResourceLocation("planks")).matches(new ResourceLocation("oak_planks")),
                "an item in the tag");
        checkEquals(helper, CraftTrigger.tag(new ResourceLocation("planks")),
                roundTrip(CraftTrigger.tag(new ResourceLocation("planks"))), "a tag craft trigger");

        checkKey(helper, CraftTrigger.item(Items.CRAFTING_TABLE).description(), "arcana.trigger.craft", "an item");
        checkKey(helper, CraftTrigger.tag(new ResourceLocation("planks")).description(), "arcana.trigger.craft_tag",
                "a tag");
        check(helper, CraftTrigger.tag(Constants.resource("empty_tag")).description() == null,
                "no description for an empty tag");
        helper.succeed();
    }

    /** {@code arcana:worked_wood} is automatic knowledge needing aspect theory and crafted planks of any kind. */
    @GameTest(template = "empty")
    public static void craftingRecordsAndUnlocks(GameTestHelper helper) {
        Knowledge wood = knowledge("worked_wood");
        ServerPlayer player = player(helper);
        knowledge().forceUnlock(player, knowledge("aspect_theory"));
        check(helper, !knowledge().hasUnlocked(player, wood), "waits for its trigger");

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, new ItemStack(Items.BIRCH_PLANKS),
                new SimpleContainer(9)));
        check(helper, CraftProgress.INSTANCE.crafted(player).contains(new ResourceLocation("birch_planks")),
                "the craft is recorded");
        check(helper, knowledge().hasUnlocked(player, wood), "unlocked by crafting planks");
        check(helper, !CraftProgress.INSTANCE.record(player, new ResourceLocation("birch_planks")), "recorded only once");

        ServerPlayer machine = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_machine"));
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(machine, new ItemStack(Items.OAK_PLANKS),
                new SimpleContainer(9)));
        check(helper, CraftProgress.INSTANCE.crafted(machine).isEmpty(), "fake players' crafts don't count");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftsSaveAndLoad(GameTestHelper helper) {
        PlayerCrafts crafts = new PlayerCrafts();
        crafts.add(new ResourceLocation("crafting_table"));
        crafts.add(new ResourceLocation("othermod", "gone"));
        CompoundTag tag = new CompoundTag();
        crafts.save(tag);
        PlayerCrafts loaded = new PlayerCrafts();
        loaded.load(tag);
        checkEquals(helper, crafts.all(), loaded.all(), "crafts after saving and loading");

        ServerPlayer player = player(helper);
        CraftProgress.INSTANCE.record(player, new ResourceLocation("crafting_table"));
        CompoundTag saved = KnowledgeSavedData.get(player.server).save(new CompoundTag());
        CompoundTag triggers = saved.getCompound("players").getCompound(player.getUUID().toString())
                .getCompound("triggers");
        check(helper, triggers.contains(CraftTrigger.TYPE.toString()), "crafts are saved under the player's triggers");
        helper.succeed();
    }
}
