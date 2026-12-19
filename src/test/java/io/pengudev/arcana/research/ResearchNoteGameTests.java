package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.common.research.ResearchNotes.Check;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.Objects;
import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ResearchNoteGameTests {

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static Knowledge knowledge(String path) {
        return Objects.requireNonNull(ArcanaAPI.get().knowledge().get(Constants.resource(path)),
                "missing sample knowledge " + path);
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

    /** {@code arcana:aspect_theory} is research knowledge with two aspects and no prerequisites. */
    @GameTest(template = "empty")
    public static void writingTakesPaperAndInk(GameTestHelper helper) {
        Knowledge theory = knowledge("aspect_theory");
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        checkEquals(helper, 4, ResearchNotes.inkCost(theory), "ink for two aspects");

        checkEquals(helper, Check.NO_PAPER, ResearchNotes.check(player, theory), "without paper");
        inventory.add(new ItemStack(Items.PAPER, 2));
        checkEquals(helper, Check.NO_INK, ResearchNotes.check(player, theory), "without ink");
        ItemStack low = new ItemStack(ArcanaItems.SCRIBING_TOOLS.get());
        ScribingToolsItem.useInk(low, ScribingToolsItem.CAPACITY - 3);
        inventory.setItem(10, low);
        checkEquals(helper, Check.NO_INK, ResearchNotes.check(player, theory), "with too little ink");
        ItemStack full = new ItemStack(ArcanaItems.SCRIBING_TOOLS.get());
        inventory.setItem(11, full);
        checkEquals(helper, Check.OK, ResearchNotes.check(player, theory), "with paper and ink");

        checkEquals(helper, Check.OK, ResearchNotes.write(player, theory), "write");
        checkEquals(helper, 1, inventory.countItem(Items.PAPER), "paper left");
        checkEquals(helper, 3, ScribingToolsItem.ink(low), "the low tools untouched");
        checkEquals(helper, ScribingToolsItem.CAPACITY - 4, ScribingToolsItem.ink(full),
                "ink taken from the full tools");
        check(helper, ResearchNotes.hasNote(player, theory.id()), "carries the note");
        boolean found = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ArcanaItems.RESEARCH_NOTE.get())) {
                checkEquals(helper, theory.id(), ResearchNoteItem.knowledge(stack), "the note's knowledge");
                found = true;
            }
        }
        check(helper, found, "the note is in the inventory");

        checkEquals(helper, Check.HAS_NOTE, ResearchNotes.check(player, theory), "one note at a time");
        checkEquals(helper, Check.HAS_NOTE, ResearchNotes.write(player, theory), "no second note");
        checkEquals(helper, 1, inventory.countItem(Items.PAPER), "no paper taken for it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyAvailableResearch(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().add(new ItemStack(Items.PAPER));
        player.getInventory().add(new ItemStack(ArcanaItems.SCRIBING_TOOLS.get()));

        checkEquals(helper, Check.NOT_AVAILABLE, ResearchNotes.check(player, knowledge("arcane_crafting")),
                "without its prerequisite");
        checkEquals(helper, Check.NOT_RESEARCH, ResearchNotes.check(player, knowledge("elemental_attunement")),
                "purchase knowledge");
        checkEquals(helper, Check.NOT_RESEARCH, ResearchNotes.check(player, null), "no knowledge");
        ArcanaAPI.get().knowledge().forceUnlock(player, knowledge("aspect_theory"));
        checkEquals(helper, Check.ALREADY_KNOWN, ResearchNotes.check(player, knowledge("aspect_theory")), "known");
        checkEquals(helper, Check.OK, ResearchNotes.check(player, knowledge("arcane_crafting")),
                "with its prerequisite");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeWritesForFree(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().instabuild = true;
        Knowledge theory = knowledge("aspect_theory");
        checkEquals(helper, Check.OK, ResearchNotes.write(player, theory), "written without paper or ink");
        check(helper, ResearchNotes.hasNote(player, theory.id()), "carries the note");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void completedNoteTeaches(GameTestHelper helper) {
        Knowledge theory = knowledge("aspect_theory");
        ServerPlayer player = player(helper);
        ItemStack note = ResearchNotes.completed(theory.id());
        player.setItemInHand(InteractionHand.MAIN_HAND, note);

        note.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(helper, ArcanaAPI.get().knowledge().hasUnlocked(player, theory), "learned");
        check(helper, player.getMainHandItem().isEmpty(), "the note is used up");

        ItemStack again = ResearchNotes.completed(theory.id());
        player.setItemInHand(InteractionHand.MAIN_HAND, again);
        again.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        checkEquals(helper, 1, player.getMainHandItem().getCount(), "a note for known research is kept");
        checkEquals(helper, Check.ALREADY_KNOWN, ResearchNotes.check(player, theory), "no new note once known");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void completedNoteNeedsPrerequisites(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Knowledge locked = null;
        for (Knowledge each : ArcanaAPI.get().knowledge().getAll()) {
            if (!each.preRequisite().isEmpty() && !ArcanaAPI.get().knowledge().hasUnlocked(player, each) &&
                    each.preRequisite().stream().anyMatch(p -> !ArcanaAPI.get().knowledge().hasUnlocked(player, p))) {
                locked = each;
                break;
            }
        }
        check(helper, locked != null, "some knowledge has prerequisites");
        player.setItemInHand(InteractionHand.MAIN_HAND, ResearchNotes.completed(locked.id()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(helper, !ArcanaAPI.get().knowledge().hasUnlocked(player, locked), "not learned");
        checkEquals(helper, 1, player.getMainHandItem().getCount(), "the note is kept");
        helper.succeed();
    }
}
