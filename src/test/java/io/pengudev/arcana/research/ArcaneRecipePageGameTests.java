package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.AspectSlot;
import io.pengudev.arcana.client.gui.arcanum.page.RecipeDisplays;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** How arcane recipes and vis costs are laid out on arcanum pages. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcaneRecipePageGameTests {

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anArcaneRecipeShowsItsGridAndVis(GameTestHelper helper) {
        // 4 dirt in the top left 2x2 make a diamond for 5 fire and 2 order.
        ArcaneRecipe recipe = (ArcaneRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "arcane_diamond")).orElseThrow();
        RecipeDisplay display = RecipeDisplays.arcane(recipe);
        checkEquals(helper, 4, display.slots().size(), "slots");
        checkEquals(helper, List.of(10, 34, 10, 34), display.slots().stream().map(RecipeDisplay.Slot::x).toList(),
                "slot columns");
        checkEquals(helper, List.of(10, 10, 34, 34), display.slots().stream().map(RecipeDisplay.Slot::y).toList(),
                "slot rows");
        checkEquals(helper, List.of(ArcanaAspects.ORDER, ArcanaAspects.FIRE),
                display.aspects().stream().map(AspectSlot::aspect).toList(), "vis in the table's order");
        checkEquals(helper, List.of(2F, 5F), display.aspects().stream().map(AspectSlot::amount).toList(), "amounts");
        checkEquals(helper, 86, display.aspects().get(0).y(), "under the grid");
        checkEquals(helper, 105, display.height(), "height, with 12 pixel icons and their amounts under them");
        checkEquals(helper, 12, display.aspects().get(0).size(), "icon size");
        // A recipe page: a title of two lines, the result frame and the display all fit on one page.
        int page = 24 + 20 + 6 + display.drawnHeight();
        if (page > PageLayout.PAGE_HEIGHT) {
            helper.fail("a recipe page with a two line title is " + page + " pixels tall");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFreeArcaneRecipeHasNoVisRow(GameTestHelper helper) {
        ArcaneRecipe recipe = (ArcaneRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "arcane_free_emerald")).orElseThrow();
        RecipeDisplay display = RecipeDisplays.arcane(recipe);
        checkEquals(helper, List.of(), display.aspects(), "no vis");
        checkEquals(helper, 84, display.height(), "just the grid");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aspectRowsAreCentredAndFitThePage(GameTestHelper helper) {
        List<AspectSlot> two = AspectSlot.row(List.of(new AspectStack(ArcanaAspects.FIRE, 1),
                new AspectStack(ArcanaAspects.WATER, 1)), 84, 0);
        checkEquals(helper, List.of(24, 44), two.stream().map(AspectSlot::x).toList(), "two, 20 apart, centred");

        List<AspectSlot> six = AspectSlot.row(Collections.nCopies(6, new AspectStack(ArcanaAspects.FIRE, 1)),
                PageLayout.PAGE_WIDTH, 0);
        int left = six.get(0).x();
        int right = six.get(5).x() + AspectSlot.SIZE;
        if (left < 0 || right > PageLayout.PAGE_WIDTH) {
            helper.fail("six don't fit the page: " + left + " to " + right);
        }
        checkEquals(helper, 17, six.get(1).x() - six.get(0).x(), "six, 17 apart");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void sixVisCostsHaveRoomForTheirAmountsAndFitThePage(GameTestHelper helper) {
        // The goggles cost every primal.
        ArcaneRecipe recipe = (ArcaneRecipe) helper.getLevel().getRecipeManager()
                .byKey(Constants.resource("goggles_of_revealing")).orElseThrow();
        RecipeDisplay display = RecipeDisplays.arcane(recipe);
        List<AspectSlot> vis = display.aspects();
        checkEquals(helper, 6, vis.size(), "every primal");
        // "200" is 17 pixels wide; at three quarters size, under 13.
        checkEquals(helper, 18, vis.get(1).x() - vis.get(0).x(), "icons 18 apart");
        float displayLeft = (PageLayout.PAGE_WIDTH - display.drawnWidth()) / 2F;
        float left = displayLeft + vis.get(0).x() * display.scale();
        float right = displayLeft + (vis.get(5).x() + vis.get(5).size()) * display.scale();
        if (left < 0 || right > PageLayout.PAGE_WIDTH) {
            helper.fail("the row runs off the page: " + left + " to " + right);
        }
        helper.succeed();
    }
}
