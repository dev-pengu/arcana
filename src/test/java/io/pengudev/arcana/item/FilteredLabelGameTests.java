package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.integration.recipeviewer.FilteredLabelDisplays;

import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class FilteredLabelGameTests {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static CraftingContainer grid(ItemStack... stacks) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {

            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            grid.setItem(i * 2, stacks[i]);
        }
        return grid;
    }

    private static Optional<CraftingRecipe> recipe(GameTestHelper helper, CraftingContainer grid) {
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aLabelAndAPhialMakeAFilteredLabelAndKeepThePhial(GameTestHelper helper) {
        ItemStack phial = ArcanaItems.PHIAL.get().of(ArcanaAspects.FIRE, 5);
        CraftingContainer grid = grid(new ItemStack(ArcanaItems.JAR_LABEL.get()), phial);
        CraftingRecipe recipe = recipe(helper, grid).orElseThrow(() -> new GameTestAssertException("no recipe"));
        ItemStack result = recipe.assemble(grid, helper.getLevel().registryAccess());
        check(result.is(ArcanaItems.JAR_LABEL.get()) && JarLabelItem.getAspect(result) == ArcanaAspects.FIRE,
                "a fire label");
        NonNullList<ItemStack> left = recipe.getRemainingItems(grid);
        ItemStack back = left.get(2);
        check(PhialItem.getAspect(back) == ArcanaAspects.FIRE && PhialItem.getAmount(back) == 5,
                "the phial comes back as it was");
        check(left.get(0).isEmpty(), "the label is used");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyAPlainLabelAndAFilledPhialCraft(GameTestHelper helper) {
        ItemStack fire = ArcanaItems.PHIAL.get().of(ArcanaAspects.FIRE, 5);
        ItemStack label = new ItemStack(ArcanaItems.JAR_LABEL.get());
        check(recipe(helper, grid(label.copy(), new ItemStack(ArcanaItems.PHIAL.get()))).isEmpty(), "empty phial");
        check(recipe(helper, grid(ArcanaItems.JAR_LABEL.get().of(ArcanaAspects.WATER), fire.copy())).isEmpty(),
                "already filtered");
        check(recipe(helper, grid(label.copy(), label.copy(), fire.copy())).isEmpty(), "two labels");
        check(recipe(helper, grid(label.copy(), fire.copy(), fire.copy())).isEmpty(), "two phials");
        check(recipe(helper, grid(label.copy(), fire.copy(), new ItemStack(Items.STICK))).isEmpty(), "extra item");
        check(recipe(helper, grid(label.copy())).isEmpty(), "label alone");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theViewersDisplayMatchesTheRealRecipeForEveryAspect(GameTestHelper helper) {
        List<ShapelessRecipe> displays = FilteredLabelDisplays.recipes();
        int aspects = 0;
        for (Aspect ignored : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            aspects++;
        }
        check(displays.size() == aspects, "one display per aspect");
        for (ShapelessRecipe display : displays) {
            ItemStack label = display.getIngredients().get(0).getItems()[0];
            ItemStack phial = display.getIngredients().get(1).getItems()[0];
            CraftingContainer grid = grid(label.copy(), phial.copy());
            CraftingRecipe real = recipe(helper, grid)
                    .orElseThrow(() -> new GameTestAssertException("no real recipe for " + display.getId()));
            ItemStack made = real.assemble(grid, helper.getLevel().registryAccess());
            check(ItemStack.isSameItemSameTags(made, display.getResultItem(helper.getLevel().registryAccess())),
                    display.getId() + " shows what the real recipe makes");
        }
        helper.succeed();
    }
}
