package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.AspectSlot;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Backdrop;
import io.pengudev.arcana.client.gui.arcanum.page.RecipeDisplays;
import io.pengudev.arcana.common.recipe.alchemy.CrucibleRecipe;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Objects;

/** How alchemy recipes are laid out on arcanum pages: the crucible, its aspects, the catalyst and the arrow. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlchemyRecipePageGameTests {

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    /** Checks every aspect sits inside the pot: below the rim, above the legs, within its sides. */
    private static void checkInsideThePot(GameTestHelper helper, RecipeDisplay display) {
        Backdrop pot = Objects.requireNonNull(display.backdrop());
        for (AspectSlot aspect : display.aspects()) {
            check(helper, aspect.x() >= 2 && aspect.x() + aspect.size() <= pot.width() - 2 &&
                    aspect.y() >= pot.y() + 8 && aspect.y() + aspect.height() <= pot.y() + 44,
                    aspect.aspect() + " at " + aspect.x() + "," + aspect.y() + " isn't inside the pot");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anAlchemyRecipeShowsTheCatalystThrownIntoTheCrucible(GameTestHelper helper) {
        // An iron ingot in 5 order and 2 crystal makes two gold.
        AlchemyRecipe recipe = (AlchemyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "alchemy_gold")).orElseThrow();
        RecipeDisplay display = RecipeDisplays.alchemy(recipe);

        Backdrop pot = Objects.requireNonNull(display.backdrop());
        checkEquals(helper, List.of(78, 18, 63, 53), List.of(pot.u(), pot.v(), pot.width(), pot.height()),
                "the crucible from the overlay");
        checkEquals(helper, 1, display.overlays().size(), "the arrow");
        Backdrop arrow = display.overlays().get(0);
        checkEquals(helper, List.of(23, 150), List.of(arrow.u(), arrow.v()), "the curved arrow from the overlay");
        check(helper, arrow.y() + arrow.height() > pot.y() && arrow.y() < pot.y(),
                "the arrow's head reaches just over the crucible's rim");

        checkEquals(helper, 1, display.slots().size(), "the catalyst");
        RecipeDisplay.Slot catalyst = display.slots().get(0);
        check(helper, catalyst.stacks().size() == 1 && catalyst.stacks().get(0).is(Items.IRON_INGOT), "iron");
        check(helper, catalyst.x() + 16 <= arrow.x() && catalyst.y() + 16 <= pot.y() + 2,
                "left of the arrow, above the crucible");

        checkEquals(helper, List.of(ArcanaAspects.ORDER, ArcanaAspects.CRYSTAL),
                display.aspects().stream().map(AspectSlot::aspect).toList(), "the aspects, in the recipe's order");
        checkEquals(helper, List.of(5F, 2F), display.aspects().stream().map(AspectSlot::amount).toList(), "amounts");
        checkInsideThePot(helper, display);

        // A recipe page: a title of two lines, the result frame and the display all fit on one page.
        int page = 24 + 20 + 6 + display.drawnHeight();
        check(helper, page <= PageLayout.PAGE_HEIGHT, "a page with a two line title is " + page + " pixels tall");
        check(helper, display.drawnWidth() <= PageLayout.PAGE_WIDTH, "fits the page's width");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void manyAspectsWrapIntoRowsInsideThePot(GameTestHelper helper) {
        List<AspectStack> stacks = List.of(new AspectStack(ArcanaAspects.AIR, 1),
                new AspectStack(ArcanaAspects.WATER, 2), new AspectStack(ArcanaAspects.ORDER, 3),
                new AspectStack(ArcanaAspects.CHAOS, 4), new AspectStack(ArcanaAspects.EARTH, 5),
                new AspectStack(ArcanaAspects.FIRE, 60));
        AlchemyRecipe recipe = new CrucibleRecipe(new ResourceLocation("arcana_test", "six"),
                Ingredient.of(Items.STICK), AspectList.of(stacks), new ItemStack(Items.DIAMOND), List.of());
        RecipeDisplay display = RecipeDisplays.alchemy(recipe);
        checkEquals(helper, 6, display.aspects().size(), "all six");
        checkEquals(helper, 2L, display.aspects().stream().map(AspectSlot::y).distinct().count(), "in two rows");
        checkEquals(helper, 10, display.aspects().get(0).size(), "smaller icons for two rows");
        checkInsideThePot(helper, display);
        helper.succeed();
    }
}
