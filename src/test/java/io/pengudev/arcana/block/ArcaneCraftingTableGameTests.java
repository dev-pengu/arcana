package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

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

    /** Has a player right-click the top of the block at the position with the stack. */
    private static ItemStack click(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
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
}
