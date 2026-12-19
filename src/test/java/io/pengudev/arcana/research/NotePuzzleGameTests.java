package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.menu.ResearchTableMenu;
import io.pengudev.arcana.common.menu.ResearchTableMenu.Action;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.puzzle.Hex;
import io.pengudev.arcana.common.research.puzzle.LinkGraph;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;
import io.pengudev.arcana.common.research.puzzle.PuzzleGenerator;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class NotePuzzleGameTests {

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

    /** A combination aspect whose two parts are different and don't link to each other. */
    private static CombinationAspect combination() {
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutPrimalsOrSins()) {
            if (aspect instanceof CombinationAspect combination) {
                Aspect left = combination.parts().left().get();
                Aspect right = combination.parts().right().get();
                if (!left.equals(right) && !NotePuzzle.related(left, right)) {
                    return combination;
                }
            }
        }
        throw new IllegalStateException("no suitable combination aspects");
    }

    /** A puzzle with the combination's two parts fixed two cells apart, so the combination links them. */
    private static NotePuzzle twoParts(CombinationAspect combination) {
        return new NotePuzzle(2, Map.of(new Hex(-1, 0), combination.parts().left().get(), new Hex(1, 0),
                combination.parts().right().get()), Map.of(), Set.of(new Hex(2, -2)));
    }

    @GameTest(template = "empty")
    public static void linkingSolves(GameTestHelper helper) {
        CombinationAspect combination = combination();
        Aspect left = combination.parts().left().get();
        NotePuzzle puzzle = twoParts(combination);
        check(helper, !puzzle.isSolved(), "unsolved at first");
        check(helper, NotePuzzle.related(combination, left), "a combination links to its parts");
        check(helper, NotePuzzle.related(left, combination), "both ways");
        check(helper, !NotePuzzle.related(left, left), "an aspect doesn't link to itself");

        NotePuzzle wrong = puzzle.place(Hex.CENTRE, left);
        check(helper, !wrong.isSolved(), "a part doesn't link the two");
        check(helper, !wrong.linkedToFixed().contains(Hex.CENTRE), "nor is it linked");

        NotePuzzle solved = puzzle.place(Hex.CENTRE, combination);
        check(helper, solved.isSolved(), "the combination links them");
        check(helper, solved.linkedToFixed().contains(Hex.CENTRE), "and is linked");
        check(helper, !solved.clear(Hex.CENTRE).isSolved(), "clearing it undoes it");
        check(helper, !puzzle.canPlace(new Hex(-1, 0)), "fixed cells are taken");
        check(helper, !puzzle.canPlace(new Hex(3, 0)), "off the grid");
        check(helper, !puzzle.canPlace(new Hex(2, -2)), "blocked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void puzzlesSaveAndLoad(GameTestHelper helper) {
        CombinationAspect combination = combination();
        NotePuzzle puzzle = twoParts(combination).place(new Hex(0, 1), combination);
        CompoundTag tag = puzzle.save();
        checkEquals(helper, puzzle, NotePuzzle.load(tag), "round trip");
        helper.succeed();
    }

    /** {@code arcana:arcane_crafting} has three aspects and complexity 2. */
    @GameTest(template = "empty")
    public static void generatedOnTheEdge(GameTestHelper helper) {
        Knowledge crafting = Objects.requireNonNull(ArcanaAPI.get().knowledge().get(Constants.resource(
                "arcane_crafting")));
        NotePuzzle puzzle = Objects.requireNonNull(NotePuzzle.generate(crafting, RandomSource.create(1)));
        checkEquals(helper, 4, puzzle.radius(), "radius for complexity 2");
        check(helper, !puzzle.blocked().isEmpty(), "some cells blocked");
        checkEquals(helper, 3, puzzle.fixed().size(), "one cell for each aspect");
        puzzle.fixed().keySet().forEach(hex -> checkEquals(helper, 4, hex.distanceFromCentre(), "on the edge"));
        check(helper, puzzle.placed().isEmpty(), "nothing placed");
        helper.succeed();
    }

    /**
     * Every generated puzzle can be solved: the solution it was built around fits the free cells and
     * links every fixed aspect. Tried for many layouts of every pair of primals and some combinations,
     * at every complexity.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyPuzzleIsSolvable(GameTestHelper helper) {
        LinkGraph graph = LinkGraph.registered();
        List<Aspect> aspects = new ArrayList<>();
        ArcanaAPI.get().aspect().getWithoutEmpty().forEach(aspects::add);
        List<List<Aspect>> sets = new ArrayList<>();
        for (int i = 0; i < aspects.size(); i += 3) {
            for (int j = i + 1; j < aspects.size(); j += 5) {
                sets.add(List.of(aspects.get(i), aspects.get(j)));
            }
        }
        for (int i = 0; i + 4 < aspects.size(); i += 4) {
            sets.add(List.of(aspects.get(i), aspects.get(i + 1), aspects.get(i + 2), aspects.get(i + 4)));
        }
        sets.add(List.of(aspects.get(0)));
        RandomSource random = RandomSource.create(42);
        int puzzles = 0;
        for (List<Aspect> set : sets) {
            for (int complexity = 0; complexity <= 5; complexity++) {
                for (int layout = 0; layout < 3; layout++) {
                    PuzzleGenerator.Generated generated = PuzzleGenerator.generate(set, complexity, graph, random);
                    NotePuzzle puzzle = generated.puzzle();
                    NotePuzzle solved = puzzle;
                    for (Map.Entry<Hex, Aspect> cell : generated.solution().entrySet()) {
                        if (!solved.canPlace(cell.getKey())) {
                            helper.fail("solution cell " + cell.getKey() + " isn't free for " + set + " at " +
                                    complexity);
                        }
                        solved = solved.place(cell.getKey(), cell.getValue());
                    }
                    if (!solved.isSolved()) {
                        helper.fail("unsolvable puzzle for " + set.stream().map(Aspect::id).toList() +
                                " at complexity " + complexity);
                    }
                    if (puzzle.radius() < PuzzleGenerator.radius(complexity, Math.max(2, set.size()))) {
                        helper.fail("grid smaller than its complexity calls for");
                    }
                    if (complexity >= 2 && puzzle.blocked().isEmpty()) {
                        helper.fail("nothing blocked at complexity " + complexity);
                    }
                    puzzles++;
                }
            }
        }
        check(helper, puzzles > 100, "tried " + puzzles + " puzzles");
        helper.succeed();
    }

    /** Every pair of usable aspects can be linked, on the smallest grid, where room is tightest. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void everyPairLinks(GameTestHelper helper) {
        LinkGraph graph = LinkGraph.registered();
        List<Aspect> aspects = new ArrayList<>();
        ArcanaAPI.get().aspect().getWithoutEmpty().forEach(aspects::add);
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < aspects.size(); i++) {
            for (int j = i + 1; j < aspects.size(); j++) {
                List<Aspect> pair = List.of(aspects.get(i), aspects.get(j));
                PuzzleGenerator.Generated generated = PuzzleGenerator.generate(pair, 0, graph, random);
                NotePuzzle solved = generated.puzzle();
                for (Map.Entry<Hex, Aspect> cell : generated.solution().entrySet()) {
                    solved = solved.place(cell.getKey(), cell.getValue());
                }
                if (!solved.isSolved()) {
                    helper.fail("can't link " + pair.stream().map(Aspect::id).toList());
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gridGrowsWithComplexity(GameTestHelper helper) {
        checkEquals(helper, 2, PuzzleGenerator.radius(0, 2), "complexity 0");
        checkEquals(helper, 3, PuzzleGenerator.radius(1, 2), "complexity 1");
        checkEquals(helper, 5, PuzzleGenerator.radius(3, 2), "complexity 3");
        checkEquals(helper, PuzzleGenerator.MAX_RADIUS, PuzzleGenerator.radius(100, 2), "capped");
        checkEquals(helper, 4, PuzzleGenerator.radius(0, 12), "room for many aspects");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tablePlacesClearsAndCompletes(GameTestHelper helper) {
        CombinationAspect combination = combination();
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        ItemStackHandler table = new ItemStackHandler(ResearchTableBlockEntity.SLOTS);
        ItemStack note = new ItemStack(ArcanaItems.RESEARCH_NOTE.get());
        ResearchNoteItem.setKnowledge(note, Constants.resource("aspect_theory"));
        ResearchNoteItem.setPuzzle(note, twoParts(combination));
        table.setStackInSlot(ResearchTableBlockEntity.NOTE_SLOT, note);
        ResearchTableMenu menu = new ResearchTableMenu(0, player.getInventory(), table, ContainerLevelAccess.NULL,
                BlockPos.ZERO);
        var points = ArcanaAPI.get().researchPoints();

        menu.perform(player, Action.PLACE, new Hex(0, 1), combination, 1);
        check(helper, ResearchNoteItem.puzzle(menu.note()).placed().isEmpty(), "nothing placed without ink");

        table.setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT, new ItemStack(ArcanaItems.SCRIBING_TOOLS.get()));
        menu.perform(player, Action.PLACE, new Hex(0, 1), combination, 1);
        check(helper, ResearchNoteItem.puzzle(menu.note()).placed().isEmpty(), "nothing placed without points");

        Aspect left = combination.parts().left().get();
        Aspect right = combination.parts().right().get();
        // know the parts, but not the combination, so combining discovers it
        DiscoveryGameTests.discoverEverything(player);
        points.forgetDiscovery(player, combination);
        points.addPoints(player, left, 3);
        points.addPoints(player, right, 3);
        menu.perform(player, Action.COMBINE, Hex.CENTRE, combination, 2);
        checkEquals(helper, 2, points.getPoints(player, combination), "combined two");
        check(helper, points.isDiscovered(player, combination), "combining discovers");

        points.forgetDiscovery(player, combination);
        menu.perform(player, Action.PLACE, new Hex(0, 1), combination, 1);
        check(helper, ResearchNoteItem.puzzle(menu.note()).placed().isEmpty(), "nothing undiscovered placed");
        points.discover(player, combination);

        menu.perform(player, Action.PLACE, new Hex(0, 1), combination, 1);
        checkEquals(helper, combination, ResearchNoteItem.puzzle(menu.note()).placed().get(new Hex(0, 1)),
                "placed");
        checkEquals(helper, 1, points.getPoints(player, combination), "a point spent");
        checkEquals(helper, ScribingToolsItem.CAPACITY - 1, ScribingToolsItem.ink(menu.tools()), "a drop of ink");

        menu.perform(player, Action.CLEAR, new Hex(0, 1), null, 1);
        check(helper, ResearchNoteItem.puzzle(menu.note()).placed().isEmpty(), "cleared");
        checkEquals(helper, 2, points.getPoints(player, combination), "the point back");
        checkEquals(helper, ScribingToolsItem.CAPACITY - 1, ScribingToolsItem.ink(menu.tools()), "not the ink");

        menu.perform(player, Action.CLEAR, new Hex(-1, 0), null, 1);
        check(helper, menu.note().is(ArcanaItems.RESEARCH_NOTE.get()) &&
                ResearchNoteItem.puzzle(menu.note()).fixed().size() == 2, "fixed aspects can't be cleared");

        menu.perform(player, Action.PLACE, Hex.CENTRE, combination, 1);
        check(helper, menu.note().is(ArcanaItems.COMPLETED_RESEARCH_NOTE.get()), "solving completes the note");
        checkEquals(helper, Constants.resource("aspect_theory"), ResearchNoteItem.knowledge(menu.note()),
                "for the same knowledge");
        check(helper, ResearchNoteItem.puzzle(menu.note()) == null, "with no puzzle left");
        helper.succeed();
    }
}
