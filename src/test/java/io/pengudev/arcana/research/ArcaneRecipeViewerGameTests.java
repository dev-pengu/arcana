package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneTransferWarning;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.recipe.ArcaneRecipe;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** How arcane recipes are laid out in JEI, REI and EMI. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcaneRecipeViewerGameTests {

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    private static ArcaneRecipeView view(GameTestHelper helper, ResourceLocation id) {
        ArcaneRecipe recipe = (ArcaneRecipe) helper.getLevel().getRecipeManager().byKey(id).orElseThrow();
        return ArcaneRecipeView.of(recipe, helper.getLevel().registryAccess());
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aShapedRecipeKeepsItsShapeInTheGrid(GameTestHelper helper) {
        // 4 dirt in the top left 2x2 make a diamond for 5 fire and 2 order.
        ArcaneRecipeView view = view(helper, new ResourceLocation("arcana_test", "arcane_diamond"));
        for (int i = 0; i < 9; i++) {
            boolean dirt = i == 0 || i == 1 || i == 3 || i == 4;
            checkEquals(helper, dirt, view.grid().get(i).test(Items.DIRT.getDefaultInstance()), "cell " + i);
        }
        checkEquals(helper, false, view.shapeless(), "shaped");
        checkEquals(helper, Items.DIAMOND, view.result().getItem(), "result");
        checkEquals(helper, List.of(new AspectStack(ArcanaAspects.ORDER, 2), new AspectStack(ArcanaAspects.FIRE, 5)),
                view.vis(), "vis in the table's order");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void eachVisCostSitsOnItsPrimalsHex(GameTestHelper helper) {
        // The goggles cost all six primals; each goes on its own hex of the backdrop, clockwise from the top.
        ArcaneRecipeView view = view(helper, Constants.resource("goggles_of_revealing"));
        checkEquals(helper, 6, view.vis().size(), "every primal");
        int[][] hexes = { { 46, 8 }, { 89, 32 }, { 89, 82 }, { 46, 106 }, { 3, 82 }, { 3, 32 } };
        for (int i = 0; i < 6; i++) {
            checkEquals(helper, hexes[i][0], view.visX(i), view.vis().get(i).getAspect() + " left");
            checkEquals(helper, hexes[i][1], view.visY(i), view.vis().get(i).getAspect() + " top");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPartialCostKeepsEachPrimalOnItsOwnHex(GameTestHelper helper) {
        // The test diamond costs only order and fire: order on the lower right hex, fire on the upper left.
        ArcaneRecipeView view = view(helper, new ResourceLocation("arcana_test", "arcane_diamond"));
        checkEquals(helper, 89, view.visX(0), "order left");
        checkEquals(helper, 82, view.visY(0), "order top");
        checkEquals(helper, 3, view.visX(1), "fire left");
        checkEquals(helper, 32, view.visY(1), "fire top");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theGridAndResultSitInTheBackdropsFrames(GameTestHelper helper) {
        checkEquals(helper, 23, ArcaneRecipeView.gridX(0), "first cell left");
        checkEquals(helper, 34, ArcaneRecipeView.gridY(0), "first cell top");
        checkEquals(helper, 69, ArcaneRecipeView.gridX(8), "last cell left");
        checkEquals(helper, 80, ArcaneRecipeView.gridY(8), "last cell top");
        if (ArcaneRecipeView.RESULT_X + RecipeViewerAspects.SIZE > ArcaneRecipeView.WIDTH) {
            helper.fail("the result runs out of the recipe area");
        }
        helper.succeed();
    }

    private static final BlockPos TABLE = new BlockPos(1, 2, 1);

    /** The fill button's warning at a table holding this device, for the diamond: 5 fire and 2 order. */
    private static List<Component> warning(GameTestHelper helper, ItemStack device) {
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        ArcaneCraftingTableBlockEntity table = (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
        table.getInventory().setStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT, device);
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        ArcaneCraftingTableMenu menu = new ArcaneCraftingTableMenu(1, player.getInventory(), table);
        ArcaneRecipe diamond = (ArcaneRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "arcane_diamond")).orElseThrow();
        return ArcaneTransferWarning.of(menu, diamond, player);
    }

    /** A wand of hawthorn and gold, which have no discounts, holding this fire and order. */
    private static ItemStack wand(float fire, float order) {
        ItemStack wand = ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.HAWTHORN,
                ArcanaParts.GOLD);
        VisHandler vis = wand.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow();
        vis.extract(ArcanaAspects.FIRE, vis.getVis(ArcanaAspects.FIRE), false);
        vis.extract(ArcanaAspects.ORDER, vis.getVis(ArcanaAspects.ORDER), false);
        vis.insert(ArcanaAspects.FIRE, fire, false);
        vis.insert(ArcanaAspects.ORDER, order, false);
        return wand;
    }

    private static List<Object> contents(List<Component> lines) {
        return lines.stream().<Object>map(Component::getContents).toList();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theFillButtonWarnsWhenTheTableHasNoDevice(GameTestHelper helper) {
        checkEquals(helper, contents(List.of(WandText.ARCANE_NO_DEVICE.get())),
                contents(warning(helper, ItemStack.EMPTY)), "warning");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theFillButtonSaysWhichVisTheDeviceIsShortOf(GameTestHelper helper) {
        checkEquals(helper, contents(List.of(WandText.ARCANE_NOT_ENOUGH_VIS.get(),
                WandText.ARCANE_VIS_SHORT.get(AspectDisplay.name(ArcanaAspects.FIRE), "2"))),
                contents(warning(helper, wand(3, 2))), "warning");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theFillButtonHasNoWarningWhenTheDeviceCanPay(GameTestHelper helper) {
        checkEquals(helper, List.of(), warning(helper, wand(5, 2)), "warning");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aLockedRecipeShowsOnlyItsResult(GameTestHelper helper) {
        // Looking up the goggles finds the locked recipe; looking up its ingredients or vis doesn't.
        ArcaneRecipeView locked = view(helper, Constants.resource("goggles_of_revealing")).asLocked();
        checkEquals(helper, true, locked.locked(), "locked");
        checkEquals(helper, List.of(), locked.grid(), "no grid");
        checkEquals(helper, List.of(), locked.vis(), "no vis");
        checkEquals(helper, ArcanaItems.GOGGLES_OF_REVEALING.get(), locked.result().getItem(), "result");
        checkEquals(helper, Constants.resource("/locked/arcana/goggles_of_revealing"), locked.id(), "its own id");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyRecipesThatNeedKnowledgeHaveALockedForm(GameTestHelper helper) {
        List<ArcaneRecipeView> all = ArcaneRecipeView.all(helper.getLevel().getRecipeManager(),
                helper.getLevel().registryAccess());
        for (ArcaneRecipeView view : all) {
            boolean hasLocked = all.stream().anyMatch(other -> other.locked() && other.recipe() == view.recipe());
            if (!view.locked() && hasLocked == view.recipe().knowledge().isEmpty()) {
                helper.fail(view.id() + " needs knowledge " + view.recipe().knowledge() + " but locked form: " +
                        hasLocked);
            }
        }
        helper.succeed();
    }
}
