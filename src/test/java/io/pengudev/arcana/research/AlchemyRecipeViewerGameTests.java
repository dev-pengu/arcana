package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.recipe.alchemy.CrucibleRecipe;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** How alchemy recipes are laid out in JEI, REI and EMI. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlchemyRecipeViewerGameTests {

    // The pot's inside in the backdrop, from its rim to above its legs and between its sides.
    private static final int POT_LEFT = 40;
    private static final int POT_RIGHT = 96;
    private static final int POT_TOP = 29;
    private static final int POT_BOTTOM = 66;
    private static final int ARROW_LEFT = 34;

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

    private static void checkInsideThePot(GameTestHelper helper, AlchemyRecipeView view) {
        int size = RecipeViewerAspects.SIZE;
        for (int i = 0; i < view.aspects().size(); i++) {
            int x = view.aspectX(i);
            int y = view.aspectY(i);
            check(helper, x >= POT_LEFT && x + size <= POT_RIGHT && y >= POT_TOP && y + size <= POT_BOTTOM,
                    "aspect " + i + " at " + x + "," + y + " isn't inside the pot");
            for (int j = 0; j < i; j++) {
                boolean apart = Math.abs(view.aspectX(j) - x) >= size || Math.abs(view.aspectY(j) - y) >= size;
                check(helper, apart, "aspects " + j + " and " + i + " overlap");
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCatalystGoesLeftOfTheArrowAndTheAspectsInThePot(GameTestHelper helper) {
        AlchemyRecipe recipe = (AlchemyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "alchemy_gold")).orElseThrow();
        AlchemyRecipeView view = AlchemyRecipeView.of(recipe, helper.getLevel().registryAccess());
        check(helper, view.catalyst().test(new ItemStack(Items.IRON_INGOT)), "the iron catalyst");
        check(helper, AlchemyRecipeView.CATALYST_X + 16 <= ARROW_LEFT && AlchemyRecipeView.CATALYST_Y + 16 < POT_TOP,
                "the catalyst left of the arrow, above the pot");
        check(helper, view.result().is(Items.GOLD_INGOT) && view.result().getCount() == 2, "two gold");
        check(helper, AlchemyRecipeView.RESULT_X > POT_RIGHT &&
                AlchemyRecipeView.RESULT_X + 16 <= AlchemyRecipeView.WIDTH, "the result right of the pot");
        checkEquals(helper, List.of(new AspectStack(ArcanaAspects.ORDER, 5), new AspectStack(ArcanaAspects.CRYSTAL, 2)),
                view.aspects(), "the aspects, in the recipe's order");
        checkEquals(helper, view.aspectY(0), view.aspectY(1), "two aspects share a row");
        checkInsideThePot(helper, view);
        checkEquals(helper, "5", view.amountText(0).getString(), "amount");

        AlchemyRecipeView locked = view.asLocked();
        check(helper, locked.locked() && locked.aspects().isEmpty() && locked.catalyst().isEmpty() &&
                locked.result().is(Items.GOLD_INGOT), "the locked form shows only the result");
        check(helper, !locked.id().equals(view.id()), "under its own id");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void upToSixAspectsFitThePotInTwoRows(GameTestHelper helper) {
        List<AspectStack> stacks = new ArrayList<>();
        for (int count = 1; count <= 6; count++) {
            stacks.add(new AspectStack(List.of(ArcanaAspects.AIR, ArcanaAspects.WATER, ArcanaAspects.ORDER,
                    ArcanaAspects.CHAOS, ArcanaAspects.EARTH, ArcanaAspects.FIRE).get(count - 1), count));
            AlchemyRecipe recipe = new CrucibleRecipe(new ResourceLocation("arcana_test", "aspects_" + count),
                    Ingredient.of(Items.STICK), AspectList.of(stacks), new ItemStack(Items.DIAMOND), List.of());
            AlchemyRecipeView view = AlchemyRecipeView.of(recipe, helper.getLevel().registryAccess());
            checkInsideThePot(helper, view);
        }
        helper.succeed();
    }
}
