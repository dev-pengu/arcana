package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.recipe.arcane.ArcaneShapedRecipe;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.common.wand.VisCosts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.recipe.ArcaneRecipe;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.vis.VisDiscount;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Arcane recipes at the arcane crafting table, with the test recipes in {@code data/arcana_test/recipes}: 4 dirt
 * make a diamond for 5 fire and 2 order, for players who know {@code arcana_test:arcane_recipe}; cobblestone and
 * dirt make an emerald for nothing.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcaneRecipeGameTests {

    private static final BlockPos TABLE = new BlockPos(1, 2, 1);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static ServerPlayer player(GameTestHelper helper, boolean knowsRecipe) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        if (knowsRecipe) {
            Knowledge knowledge = Objects.requireNonNull(
                    ArcanaAPI.get().knowledge().get(new ResourceLocation("arcana_test", "arcane_recipe")));
            ArcanaAPI.get().knowledge().forceUnlock(player, knowledge);
        }
        player.getInventory().clearContent();
        return player;
    }

    /** A wand of hawthorn and gold, which have no discounts, holding this fire and order. */
    private static ItemStack wand(float fire, float order) {
        return wand(ArcanaParts.HAWTHORN, ArcanaParts.GOLD, fire, order);
    }

    private static ItemStack wand(Core core, Cap cap, float fire, float order) {
        ItemStack wand = ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), core, cap);
        VisHandler vis = vis(wand);
        vis.extract(ArcanaAspects.FIRE, vis.getVis(ArcanaAspects.FIRE), false);
        vis.extract(ArcanaAspects.ORDER, vis.getVis(ArcanaAspects.ORDER), false);
        vis.insert(ArcanaAspects.FIRE, fire, false);
        vis.insert(ArcanaAspects.ORDER, order, false);
        return wand;
    }

    private static VisHandler vis(ItemStack device) {
        return device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow();
    }

    /** Opens a fresh table with dirt in its top left 2x2 and the device, if any, in its slot. */
    private static ArcaneCraftingTableMenu open(GameTestHelper helper, ServerPlayer player, int dirt,
                                                ItemStack device) {
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        var table = (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
        ArcaneCraftingTableMenu menu = new ArcaneCraftingTableMenu(1, player.getInventory(), table);
        menu.getSlot(ArcaneCraftingTableMenu.DEVICE_SLOT).set(device);
        for (int slot : new int[] { 0, 1, 3, 4 }) {
            menu.getSlot(ArcaneCraftingTableMenu.GRID_START + slot).set(new ItemStack(Items.DIRT, dirt));
        }
        return menu;
    }

    private static void checkClose(GameTestHelper helper, float expected, float actual, String what) {
        check(helper, Math.abs(expected - actual) < 1e-4F, what + ": expected " + expected + ", got " + actual);
    }

    private static ItemStack result(ArcaneCraftingTableMenu menu) {
        return menu.getSlot(ArcaneCraftingTableMenu.RESULT_SLOT).getItem();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyPlayersWithTheKnowledgeCanMakeIt(GameTestHelper helper) {
        ServerPlayer player = player(helper, false);
        ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(10, 10));
        check(helper, menu.arcaneRecipe() == null, "no recipe without the knowledge");
        check(helper, result(menu).isEmpty(), "nothing made without the knowledge");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void makingItTakesItsVisFromTheDevice(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(10, 10));
        check(helper, result(menu).is(Items.DIAMOND), "makes a diamond, got " + result(menu));
        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
        check(helper, menu.getCarried().is(Items.DIAMOND), "took the diamond");
        ItemStack device = menu.device();
        checkEquals(helper, 5F, vis(device).getVis(ArcanaAspects.FIRE), "fire left");
        checkEquals(helper, 8F, vis(device).getVis(ArcanaAspects.ORDER), "order left");
        check(helper, menu.getGrid().isEmpty(), "the dirt was used");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void withoutEnoughVisNothingIsMade(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(4, 10));
        check(helper, menu.arcaneRecipe() != null, "the recipe is still found, to show its cost");
        check(helper, result(menu).isEmpty(), "but nothing is made");
        menu.removed(player);

        ArcaneCraftingTableMenu empty = open(helper, player, 1, ItemStack.EMPTY);
        check(helper, result(empty).isEmpty(), "nothing is made without a device");
        empty.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void shiftClickingStopsWhenTheVisRunsOut(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 3, wand(12, 10));
        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.QUICK_MOVE, player);
        checkEquals(helper, 2, player.getInventory().countItem(Items.DIAMOND), "diamonds made");
        checkEquals(helper, 1, menu.getGrid().getItem(0).getCount(), "dirt left in each slot");
        checkEquals(helper, 2F, vis(menu.device()).getVis(ArcanaAspects.FIRE), "fire left");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void creativePlayersPayNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        player.getAbilities().instabuild = true;
        try {
            ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(0, 0));
            check(helper, result(menu).is(Items.DIAMOND), "makes a diamond");
            menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
            checkEquals(helper, 0F, vis(menu.device()).getVis(ArcanaAspects.FIRE), "no fire taken");
            menu.removed(player);
        } finally {
            player.getAbilities().instabuild = false;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aRecipeWithoutVisNeedsNoDevice(GameTestHelper helper) {
        ServerPlayer player = player(helper, false);
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        var table = (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
        ArcaneCraftingTableMenu menu = new ArcaneCraftingTableMenu(1, player.getInventory(), table);
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START).set(new ItemStack(Items.COBBLESTONE));
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START + 5).set(new ItemStack(Items.DIRT));
        check(helper, result(menu).is(Items.EMERALD), "makes an emerald, got " + result(menu));
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void craftingTablesNeverMakeArcaneRecipes(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(10, 10));
        check(helper, helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, menu.getGrid(), helper.getLevel()).isEmpty(),
                "no crafting recipe matches 4 dirt");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void recipesReadAndSendTheirVisAndKnowledge(GameTestHelper helper) {
        ArcaneRecipe recipe = (ArcaneRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("arcana_test", "arcane_diamond")).orElseThrow();
        checkEquals(helper, 5F, recipe.visCost().get(ArcanaAspects.FIRE), "fire cost");
        checkEquals(helper, List.of(new ResourceLocation("arcana_test", "arcane_recipe")), recipe.knowledge(),
                "knowledge");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        ArcanaRecipes.ARCANE_SHAPED.get().toNetwork(buffer, (ArcaneShapedRecipe) recipe);
        ArcaneShapedRecipe sent = ArcanaRecipes.ARCANE_SHAPED.get().fromNetwork(recipe.getId(), buffer);
        check(helper, sent != null, "read back");
        checkEquals(helper, recipe.visCost(), sent.visCost(), "vis sent");
        checkEquals(helper, recipe.knowledge(), sent.knowledge(), "knowledge sent");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void costsMustNamePrimals(GameTestHelper helper) {
        String json = """
                {"type": "arcana:arcane_crafting_shaped", "pattern": ["D"], "key": {"D": {"item": "minecraft:dirt"}},
                 "result": {"item": "minecraft:diamond"}, "vis": [{"aspect": "arcana:%s", "amount": 1}]}
                """;
        ResourceLocation id = new ResourceLocation("arcana_test", "bad");
        try {
            ArcanaRecipes.ARCANE_SHAPED.get().fromJson(id,
                    JsonParser.parseString(json.formatted("light")).getAsJsonObject());
            helper.fail("lux isn't a primal");
        } catch (RuntimeException expected) {
            // expected
        }
        ArcanaRecipes.ARCANE_SHAPED.get().fromJson(id,
                JsonParser.parseString(json.formatted("water")).getAsJsonObject());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void visAllCostsEveryPrimalAndEntriesReplaceIt(GameTestHelper helper) {
        String json = """
                {"type": "arcana:arcane_crafting_shapeless", "ingredients": [{"item": "minecraft:dirt"}],
                 "result": {"item": "minecraft:diamond"}, "vis_all": 3,
                 "vis": [{"aspect": "arcana:fire", "amount": 10}]}
                """;
        ArcaneRecipe recipe = ArcanaRecipes.ARCANE_SHAPELESS.get().fromJson(
                new ResourceLocation("arcana_test", "all"), JsonParser.parseString(json).getAsJsonObject());
        checkEquals(helper, 6, recipe.visCost().size(), "every primal");
        checkEquals(helper, 10F, recipe.visCost().get(ArcanaAspects.FIRE), "fire replaced");
        checkEquals(helper, 3F, recipe.visCost().get(ArcanaAspects.WATER), "water");
        checkEquals(helper, 3F, recipe.visCost().get(ArcanaAspects.CHAOS), "chaos");
        checkEquals(helper, 0F, recipe.visCost().get(ArcanaAspects.LIGHT), "nothing else");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void arcanasDiscountsAddUp(GameTestHelper helper) {
        // Silverwood takes 10% off all vis, leather caps 10% off crafting: 20% off each cost.
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1,
                wand(ArcanaParts.SILVERWOOD, ArcanaParts.LEATHER, 10, 10));
        ArcaneRecipe recipe = Objects.requireNonNull(menu.arcaneRecipe());
        var cost = ArcaneCrafting.cost(player, menu.device(), recipe);
        checkClose(helper, 4F, cost.get(ArcanaAspects.FIRE), "fire cost");
        checkClose(helper, 1.6F, cost.get(ArcanaAspects.ORDER), "order cost");
        checkEquals(helper, 5F, recipe.visCost().get(ArcanaAspects.FIRE), "the recipe's own cost is unchanged");

        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
        check(helper, menu.getCarried().is(Items.DIAMOND), "took the diamond");
        checkClose(helper, 6F, vis(menu.device()).getVis(ArcanaAspects.FIRE), "fire left");
        checkClose(helper, 8.4F, vis(menu.device()).getVis(ArcanaAspects.ORDER), "order left");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPrimalDiscountOnlyLowersItsPrimal(GameTestHelper helper) {
        // Quartz caps take 20% off fire: 4 fire pays the 5 fire it would otherwise cost.
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1,
                wand(ArcanaParts.ICE, ArcanaParts.QUARTZ, 4, 10));
        var cost = ArcaneCrafting.cost(player, menu.device(), Objects.requireNonNull(menu.arcaneRecipe()));
        checkClose(helper, 4F, cost.get(ArcanaAspects.FIRE), "fire cost");
        checkClose(helper, 2F, cost.get(ArcanaAspects.ORDER), "order cost");
        check(helper, result(menu).is(Items.DIAMOND), "the discount makes it affordable, got " + result(menu));
        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
        checkClose(helper, 0F, vis(menu.device()).getVis(ArcanaAspects.FIRE), "fire left");
        checkClose(helper, 8F, vis(menu.device()).getVis(ArcanaAspects.ORDER), "order left");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void withoutADeviceTheFullCostShows(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ArcaneCraftingTableMenu menu = open(helper, player, 1, ItemStack.EMPTY);
        ArcaneRecipe recipe = Objects.requireNonNull(menu.arcaneRecipe());
        checkEquals(helper, recipe.visCost(), ArcaneCrafting.cost(player, menu.device(), recipe), "full cost");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void honeyCapsLowerOrdoAndPerditio(GameTestHelper helper) {
        ItemStack device = wand(ArcanaParts.ICE, ArcanaParts.HONEY, 0, 0);
        AspectList cost = AspectList.of(List.of(new AspectStack(ArcanaAspects.CHAOS, 10),
                new AspectStack(ArcanaAspects.ORDER, 10), new AspectStack(ArcanaAspects.FIRE, 10)));
        AspectList paid = VisCosts.discounted(device, null, cost, true);
        checkClose(helper, 8F, paid.get(ArcanaAspects.CHAOS), "perditio cost");
        checkClose(helper, 8F, paid.get(ArcanaAspects.ORDER), "ordo cost");
        checkClose(helper, 10F, paid.get(ArcanaAspects.FIRE), "ignis cost");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void wornGogglesLowerVisCosts(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        ItemStack goggles = new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get());
        ItemStack device = wand(10, 10);
        AspectList cost = AspectList.of(List.of(new AspectStack(ArcanaAspects.FIRE, 10)));
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, goggles.copy());
            checkClose(helper, 10F, VisCosts.discounted(device, player, cost, true).get(ArcanaAspects.FIRE),
                    "held goggles don't count");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            player.setItemSlot(EquipmentSlot.HEAD, goggles.copy());
            checkClose(helper, 9.5F, VisCosts.discounted(device, player, cost, true).get(ArcanaAspects.FIRE),
                    "worn goggles take 5% off");
            checkClose(helper, 10F, VisCosts.discounted(device, null, cost, true).get(ArcanaAspects.FIRE),
                    "without a holder there is no gear");

            ItemStack silverwood = wand(ArcanaParts.SILVERWOOD, ArcanaParts.LEATHER, 10, 10);
            checkClose(helper, 7.5F, VisCosts.discounted(silverwood, player, cost, true).get(ArcanaAspects.FIRE),
                    "they add up with the device's discounts");
        } finally {
            player.getInventory().clearContent();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void wornGogglesLetTheTablePayLess(GameTestHelper helper) {
        // 4.75 fire pays the diamond's 5 fire with goggles on.
        ServerPlayer player = player(helper, true);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
        try {
            ArcaneCraftingTableMenu menu = open(helper, player, 1, wand(4.75F, 10));
            check(helper, result(menu).is(Items.DIAMOND), "affordable with goggles, got " + result(menu));
            menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
            checkClose(helper, 0F, vis(menu.device()).getVis(ArcanaAspects.FIRE), "fire left");
            checkClose(helper, 8.1F, vis(menu.device()).getVis(ArcanaAspects.ORDER), "order left");
            menu.removed(player);
        } finally {
            player.getInventory().clearContent();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void discountsNeverGoBelowTheFloor(GameTestHelper helper) {
        // Silverwood at 95% off, with leather caps' 10% off crafting, would be free; the floor keeps a tenth.
        VisConfig config = ConfigModules.get(VisConfig.class);
        double visDiscount = config.visDiscount;
        config.visDiscount = 0.95;
        try {
            ItemStack device = wand(ArcanaParts.SILVERWOOD, ArcanaParts.LEATHER, 0, 0);
            AspectList cost = AspectList.of(List.of(new AspectStack(ArcanaAspects.FIRE, 10)));
            checkClose(helper, (float) config.minimumVisCost * 10,
                    VisCosts.discounted(device, null, cost, true).get(ArcanaAspects.FIRE), "fire cost");
        } finally {
            config.visDiscount = visDiscount;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void multiplicativeDiscountsComeOffWhatAdditiveOnesLeave(GameTestHelper helper) {
        VisDiscount discount = VisDiscount.additive(0.1F).and(VisDiscount.additive(0.1F))
                .and(VisDiscount.multiplicative(0.1F)).and(VisDiscount.multiplicative(0.5F));
        checkClose(helper, 0.8F * 0.9F * 0.5F, discount.scale(0.1F), "two additive 10%, then 10% and 50%");
        checkClose(helper, 0.1F, VisDiscount.additive(0.7F).and(VisDiscount.additive(0.7F)).scale(0.1F),
                "past 100% stops at the floor");
        checkClose(helper, 1F, VisDiscount.NONE.scale(0.1F), "none");
        helper.succeed();
    }
}
