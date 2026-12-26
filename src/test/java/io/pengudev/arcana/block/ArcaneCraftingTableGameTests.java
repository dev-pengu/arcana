package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.integration.probe.BlockProbe;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The arcane crafting table: making it from a table, and what it keeps. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcaneCraftingTableGameTests {

    private static final BlockPos TABLE = new BlockPos(1, 2, 1);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static ItemStack device(MagicDevice item) {
        return ArcanaAPI.get().wand().createDevice(item, ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
    }

    private static AspectList vis(ItemStack device) {
        return device.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow().getVis();
    }

    /**
     * Has a player who knows arcane crafting right-click the top of the block at the position with the stack.
     */
    private static ItemStack click(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        return click(helper, pos, stack, true);
    }

    private static ItemStack click(GameTestHelper helper, BlockPos pos, ItemStack stack, boolean knowsCrafting) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        if (knowsCrafting) {
            ArcanaAPI.get().knowledge().forceUnlock(player, Objects.requireNonNull(
                    ArcanaAPI.get().knowledge().get(Constants.resource("arcane_crafting"))));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absolute = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aWandTurnsATableIntoAnArcaneCraftingTableForFree(GameTestHelper helper) {
        helper.setBlock(TABLE, ArcanaBlocks.TABLE.get());
        ItemStack wand = device(ArcanaWandItems.WAND.get());
        AspectList before = vis(wand);
        ItemStack after = click(helper, TABLE, wand);
        helper.assertBlockPresent(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get(), TABLE);
        checkEquals(helper, 1, after.getCount(), "the wand is kept");
        checkEquals(helper, before, vis(after), "no vis is spent");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void convertingATableNeedsArcaneCraftingKnowledge(GameTestHelper helper) {
        helper.setBlock(TABLE, ArcanaBlocks.TABLE.get());
        ItemStack after = click(helper, TABLE, device(ArcanaWandItems.WAND.get()), false);
        helper.assertBlockPresent(ArcanaBlocks.TABLE.get(), TABLE);
        checkEquals(helper, 1, after.getCount(), "the wand is kept");
        checkEquals(helper, List.of(Constants.resource("arcane_crafting")),
                ArcanaMultiblocks.ARCANE_CRAFTING_TABLE.knowledge(), "the table's knowledge");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyDevicesThatCanCraftConvertATable(GameTestHelper helper) {
        var multiblock = ArcanaMultiblocks.ARCANE_CRAFTING_TABLE;
        check(helper, multiblock.isActivator(device(ArcanaWandItems.WAND.get())), "a wand converts");
        check(helper, multiblock.isActivator(device(ArcanaWandItems.SCEPTER.get())), "a scepter converts");
        check(helper, !multiblock.isActivator(device(ArcanaWandItems.STAFF.get())), "a staff can't craft");
        check(helper, !multiblock.isActivator(new ItemStack(Items.STICK)), "a stick isn't a device");

        helper.setBlock(TABLE, ArcanaBlocks.TABLE.get());
        click(helper, TABLE, device(ArcanaWandItems.STAFF.get()));
        helper.assertBlockPresent(ArcanaBlocks.TABLE.get(), TABLE);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theDeviceSlotTakesOneCraftingDevice(GameTestHelper helper) {
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        var table = (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
        var inventory = table.getInventory();
        int slot = ArcaneCraftingTableBlockEntity.DEVICE_SLOT;
        check(helper, !inventory.isItemValid(slot, new ItemStack(Items.STICK)), "no sticks");
        check(helper, !inventory.isItemValid(slot, device(ArcanaWandItems.STAFF.get())), "no staffs");
        check(helper, inventory.isItemValid(slot, device(ArcanaWandItems.WAND.get())), "wands");
        check(helper, inventory.isItemValid(0, new ItemStack(Items.STICK)), "anything in the grid");
        checkEquals(helper, 1, inventory.getSlotLimit(slot), "one device");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itKeepsItsGridAndDeviceAndDropsThemWhenBroken(GameTestHelper helper) {
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        var table = (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
        table.getInventory().setStackInSlot(4, new ItemStack(Items.DIAMOND, 3));
        table.getInventory().setStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT,
                device(ArcanaWandItems.WAND.get()));

        CompoundTag saved = table.saveWithoutMetadata();
        var loaded = new ArcaneCraftingTableBlockEntity(table.getBlockPos(), table.getBlockState());
        loaded.load(saved);
        checkEquals(helper, 3, loaded.getInventory().getStackInSlot(4).getCount(), "diamonds saved");
        check(helper, loaded.getInventory().getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT)
                .is(ArcanaWandItems.WAND.get()), "wand saved");

        helper.getLevel().destroyBlock(helper.absolutePos(TABLE), true);
        helper.assertItemEntityPresent(Items.DIAMOND, TABLE, 2);
        helper.assertItemEntityPresent(ArcanaWandItems.WAND.get(), TABLE, 2);
        helper.assertItemEntityPresent(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get().asItem(), TABLE, 2);
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static ArcaneCraftingTableBlockEntity placeTable(GameTestHelper helper) {
        helper.setBlock(TABLE, ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        return (ArcaneCraftingTableBlockEntity) helper.getBlockEntity(TABLE);
    }

    private static ArcaneCraftingTableMenu open(ServerPlayer player, ArcaneCraftingTableBlockEntity table) {
        player.getInventory().clearContent();
        return new ArcaneCraftingTableMenu(1, player.getInventory(), table);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void ordinaryRecipesWorkInTheGrid(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer player = player(helper);
        ArcaneCraftingTableMenu menu = open(player, table);
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START + 4).set(new ItemStack(Items.OAK_LOG, 2));
        ItemStack made = menu.getSlot(ArcaneCraftingTableMenu.RESULT_SLOT).getItem();
        check(helper, made.is(Items.OAK_PLANKS) && made.getCount() == 4, "a log makes 4 planks, got " + made);

        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.PICKUP, player);
        check(helper, menu.getCarried().is(Items.OAK_PLANKS), "picked up the planks");
        checkEquals(helper, 1, table.getInventory().getStackInSlot(4).getCount(), "one log used");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void shiftClickingTheResultCraftsAllItCan(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer player = player(helper);
        ArcaneCraftingTableMenu menu = open(player, table);
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START).set(new ItemStack(Items.OAK_LOG, 3));
        menu.clicked(ArcaneCraftingTableMenu.RESULT_SLOT, 0, ClickType.QUICK_MOVE, player);
        checkEquals(helper, 12, player.getInventory().countItem(Items.OAK_PLANKS), "planks crafted");
        check(helper, table.getInventory().getStackInSlot(0).isEmpty(), "every log used");
        check(helper, menu.getSlot(ArcaneCraftingTableMenu.RESULT_SLOT).getItem().isEmpty(), "nothing left to make");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void everyoneAtTheTableSeesTheSameResult(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer first = player(helper);
        ServerPlayer second = player(helper);
        ArcaneCraftingTableMenu firstMenu = open(first, table);
        ArcaneCraftingTableMenu secondMenu = open(second, table);
        firstMenu.getSlot(ArcaneCraftingTableMenu.GRID_START).set(new ItemStack(Items.OAK_LOG));
        check(helper, secondMenu.getSlot(ArcaneCraftingTableMenu.RESULT_SLOT).getItem().is(Items.OAK_PLANKS),
                "the other player's result updates");
        firstMenu.removed(first);
        secondMenu.removed(second);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theGridStaysInTheTableAfterClosing(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer player = player(helper);
        ArcaneCraftingTableMenu menu = open(player, table);
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START + 2).set(new ItemStack(Items.DIAMOND));
        menu.getSlot(ArcaneCraftingTableMenu.DEVICE_SLOT).set(device(ArcanaWandItems.WAND.get()));
        menu.removed(player);
        check(helper, table.getInventory().getStackInSlot(2).is(Items.DIAMOND), "the diamond stays");
        check(helper, table.getInventory().getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT)
                .is(ArcanaWandItems.WAND.get()), "the wand stays");
        checkEquals(helper, 0, player.getInventory().countItem(Items.DIAMOND), "nothing given back");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void shiftClickingADeviceFillsTheDeviceSlot(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer player = player(helper);
        ArcaneCraftingTableMenu menu = open(player, table);
        player.getInventory().setItem(0, device(ArcanaWandItems.WAND.get()));
        menu.quickMoveStack(player, ArcaneCraftingTableMenu.HOTBAR_START);
        check(helper, table.getInventory().getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT)
                .is(ArcanaWandItems.WAND.get()), "the wand went to the device slot");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theRecipeBookPlacesRecipesAndLeavesTheDevice(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        ServerPlayer player = player(helper);
        ArcaneCraftingTableMenu menu = open(player, table);
        menu.getSlot(ArcaneCraftingTableMenu.DEVICE_SLOT).set(device(ArcanaWandItems.WAND.get()));
        menu.getSlot(ArcaneCraftingTableMenu.GRID_START + 8).set(new ItemStack(Items.DIRT));
        player.getInventory().setItem(5, new ItemStack(Items.OAK_LOG, 4));
        Recipe<?> planks = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("oak_planks"))
                .orElseThrow();
        player.getRecipeBook().add(planks);
        menu.handlePlacement(false, planks, player);
        check(helper, menu.getSlot(ArcaneCraftingTableMenu.RESULT_SLOT).getItem().is(Items.OAK_PLANKS),
                "the recipe was placed: grid " + menu.getGrid().getItems() + ", inventory logs " +
                        player.getInventory().countItem(Items.OAK_LOG) + ", dirt " +
                        player.getInventory().countItem(Items.DIRT));
        checkEquals(helper, 1, player.getInventory().countItem(Items.DIRT), "the dirt went back");
        checkEquals(helper, 3, player.getInventory().countItem(Items.OAK_LOG), "one log placed");
        check(helper, table.getInventory().getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT)
                .is(ArcanaWandItems.WAND.get()), "the wand stays");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void probesShowTheDevice(GameTestHelper helper) {
        ArcaneCraftingTableBlockEntity table = placeTable(helper);
        BlockPos pos = helper.absolutePos(TABLE);
        Vec3 hit = Vec3.atCenterOf(pos);
        check(helper, BlockProbe.lines(helper.getLevel(), pos, Direction.UP, hit).isEmpty(), "nothing to show");
        table.getInventory().setStackInSlot(4, new ItemStack(Items.DIAMOND));
        check(helper, BlockProbe.lines(helper.getLevel(), pos, Direction.UP, hit).isEmpty(),
                "the grid isn't shown");
        ItemStack wand = device(ArcanaWandItems.WAND.get());
        table.getInventory().setStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT, wand);
        List<BlockProbe.Line> lines = BlockProbe.lines(helper.getLevel(), pos, Direction.UP, hit);
        checkEquals(helper, 1, lines.size(), "one line");
        check(helper, ItemStack.matches(wand, lines.get(0).item()), "the wand's icon, with its parts");
        checkEquals(helper, wand.getHoverName(), lines.get(0).text(), "the wand's name");
        List<BlockProbe.Line> sent = BlockProbe.load(BlockProbe.save(lines));
        check(helper, sent.size() == 1 && ItemStack.matches(wand, sent.get(0).item()) &&
                wand.getHoverName().equals(sent.get(0).text()), "sends to the client whole");
        helper.succeed();
    }
}
