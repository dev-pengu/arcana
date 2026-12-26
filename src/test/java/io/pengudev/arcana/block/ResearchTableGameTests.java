package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TablePart;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.integration.probe.BlockProbe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ResearchTableGameTests {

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

    /** Places a table at the position as a player facing north would, on a stone floor. */
    private static InteractionResult place(GameTestHelper helper, BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.setYRot(180);
        ItemStack stack = new ItemStack(ArcanaBlocks.RESEARCH_TABLE.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
        return ((BlockItem) stack.getItem()).place(
                new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
    }

    private static int dropped(GameTestHelper helper, BlockPos pos, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                .filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    @GameTest(template = "empty")
    public static void placesBothHalvesAndShowsContents(GameTestHelper helper) {
        BlockPos main = helper.absolutePos(new BlockPos(0, 1, 0));
        check(helper, place(helper, main).consumesAction(), "the table was placed");
        BlockState mainState = helper.getLevel().getBlockState(main);
        BlockState side = helper.getLevel().getBlockState(main.east());
        check(helper, mainState.is(ArcanaBlocks.RESEARCH_TABLE.get()), "the main half is there");
        checkEquals(helper, TablePart.MAIN, mainState.getValue(ResearchTableBlock.PART), "the clicked half");
        checkEquals(helper, Direction.NORTH, mainState.getValue(ResearchTableBlock.FACING), "facing");
        check(helper, side.is(ArcanaBlocks.RESEARCH_TABLE.get()), "the side half is to the player's right");
        checkEquals(helper, TablePart.SIDE, side.getValue(ResearchTableBlock.PART), "the right half");

        ResearchTableBlockEntity table = (ResearchTableBlockEntity) helper.getLevel().getBlockEntity(main);
        check(helper, table != null, "the main half has the block entity");
        check(helper, helper.getLevel().getBlockEntity(main.east()) == null, "the side half has none");
        table.getInventory().setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT,
                new ItemStack(ArcanaItems.SCRIBING_TOOLS.get()));
        table.getInventory().setStackInSlot(ResearchTableBlockEntity.NOTE_SLOT,
                new ItemStack(ArcanaItems.RESEARCH_NOTE.get()));
        check(helper, helper.getLevel().getBlockState(main).getValue(ResearchTableBlock.INK), "shows the ink");
        check(helper, helper.getLevel().getBlockState(main.east()).getValue(ResearchTableBlock.PAPER),
                "shows the note");
        check(helper, !table.getInventory().insertItem(ResearchTableBlockEntity.NOTE_SLOT,
                new ItemStack(Items.PAPER), true).isEmpty(), "takes only notes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingEitherHalfBreaksBoth(GameTestHelper helper) {
        BlockPos main = helper.absolutePos(new BlockPos(0, 1, 0));
        place(helper, main);
        ResearchTableBlockEntity table = (ResearchTableBlockEntity) helper.getLevel().getBlockEntity(main);
        table.getInventory().setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT,
                new ItemStack(ArcanaItems.SCRIBING_TOOLS.get()));

        helper.getLevel().destroyBlock(main.east(), true);
        check(helper, helper.getLevel().getBlockState(main).isAir(), "the main half went with the side half");
        checkEquals(helper, 1, dropped(helper, main, ArcanaBlocks.RESEARCH_TABLE.get().asItem()),
                "tables dropped");
        checkEquals(helper, 1, dropped(helper, main, ArcanaItems.SCRIBING_TOOLS.get()), "its contents dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void needsRoomForBothHalves(GameTestHelper helper) {
        BlockPos main = helper.absolutePos(new BlockPos(0, 1, 0));
        helper.getLevel().setBlockAndUpdate(main.east(), Blocks.STONE.defaultBlockState());
        check(helper, !place(helper, main).consumesAction(), "not placed without room");
        check(helper, helper.getLevel().getBlockState(main).isAir(), "nothing placed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scribingToolsHoldInk(GameTestHelper helper) {
        ItemStack tools = new ItemStack(ArcanaItems.SCRIBING_TOOLS.get());
        checkEquals(helper, ScribingToolsItem.CAPACITY, ScribingToolsItem.ink(tools), "full");
        check(helper, ScribingToolsItem.useInk(tools, 30), "used 30");
        checkEquals(helper, 70, ScribingToolsItem.ink(tools), "left");
        check(helper, !ScribingToolsItem.useInk(tools, 71), "not more than is left");
        checkEquals(helper, 70, ScribingToolsItem.ink(tools), "unchanged");
        check(helper, ScribingToolsItem.useInk(tools, 70), "used the rest");
        check(helper, !tools.isEmpty(), "empty tools don't break");
        checkEquals(helper, 0, ScribingToolsItem.ink(new ItemStack(Items.PAPER)), "paper holds no ink");
        helper.succeed();
    }

    /**
     * Right-clicks a table with scribing tools as a player facing north would, through Forge's click
     * event as the game does, and returns the player.
     */
    private static ServerPlayer useTools(GameTestHelper helper, BlockPos table, ItemStack tools) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.setYRot(180);
        player.setItemInHand(InteractionHand.MAIN_HAND, tools);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false);
        ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, table, hit);
        return player;
    }

    @GameTest(template = "empty")
    public static void toolsTurnTwoTablesIntoAResearchTable(GameTestHelper helper) {
        BlockPos left = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos right = left.east();
        helper.getLevel().setBlockAndUpdate(left, ArcanaBlocks.TABLE.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(right, ArcanaBlocks.TABLE.get().defaultBlockState());
        ItemStack tools = new ItemStack(ArcanaItems.SCRIBING_TOOLS.get());
        ScribingToolsItem.useInk(tools, 30);

        // clicking the right-hand table makes the left one the main half, as placing would
        ServerPlayer player = useTools(helper, right, tools);
        BlockState main = helper.getLevel().getBlockState(left);
        BlockState side = helper.getLevel().getBlockState(right);
        check(helper, main.is(ArcanaBlocks.RESEARCH_TABLE.get()) && side.is(ArcanaBlocks.RESEARCH_TABLE.get()),
                "both tables became the research table");
        checkEquals(helper, TablePart.MAIN, main.getValue(ResearchTableBlock.PART), "left is the main half");
        checkEquals(helper, TablePart.SIDE, side.getValue(ResearchTableBlock.PART), "right is the other half");
        checkEquals(helper, Direction.NORTH, main.getValue(ResearchTableBlock.FACING), "facing the way looked");
        check(helper, main.getValue(ResearchTableBlock.INK), "the tools show on it");
        check(helper, player.getMainHandItem().isEmpty(), "the tools left the hand");
        ResearchTableBlockEntity table = (ResearchTableBlockEntity) helper.getLevel().getBlockEntity(left);
        checkEquals(helper, ScribingToolsItem.CAPACITY - 30,
                ScribingToolsItem.ink(table.getInventory().getStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT)),
                "with their ink");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oneTableIsNotEnough(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        helper.getLevel().setBlockAndUpdate(pos, ArcanaBlocks.TABLE.get().defaultBlockState());
        ServerPlayer player = useTools(helper, pos, new ItemStack(ArcanaItems.SCRIBING_TOOLS.get()));
        check(helper, helper.getLevel().getBlockState(pos).is(ArcanaBlocks.TABLE.get()), "still a table");
        check(helper, !player.getMainHandItem().isEmpty(), "the tools are kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void probesShowItsContentsFromEitherHalf(GameTestHelper helper) {
        BlockPos main = helper.absolutePos(new BlockPos(0, 1, 0));
        place(helper, main);
        ResearchTableBlockEntity table = (ResearchTableBlockEntity) helper.getLevel().getBlockEntity(main);
        Vec3 hit = Vec3.atCenterOf(main);
        check(helper, BlockProbe.lines(helper.getLevel(), main, Direction.UP, hit).isEmpty(), "nothing to show");
        ItemStack tools = new ItemStack(ArcanaItems.SCRIBING_TOOLS.get());
        ItemStack note = new ItemStack(ArcanaItems.RESEARCH_NOTE.get());
        ResearchNoteItem.setKnowledge(note, new ResourceLocation("arcana_test", "no_such_knowledge"));
        table.getInventory().setStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT, tools);
        table.getInventory().setStackInSlot(ResearchTableBlockEntity.NOTE_SLOT, note);
        for (BlockPos half : List.of(main, main.east())) {
            List<BlockProbe.Line> lines = BlockProbe.lines(helper.getLevel(), half, Direction.UP, hit);
            checkEquals(helper, 4, lines.size(), "tools, ink, note and research, from " + half);
            check(helper, lines.get(0).item().is(ArcanaItems.SCRIBING_TOOLS.get()), "the tools' icon");
            check(helper, !lines.get(1).hasItem() && lines.get(1).text().getString().contains(
                    String.valueOf(ScribingToolsItem.ink(tools))), "their ink");
            check(helper, lines.get(2).item().is(ArcanaItems.RESEARCH_NOTE.get()), "the note's icon");
            check(helper, lines.get(3).text().getString().contains("arcana_test:no_such_knowledge"),
                    "what it's research for, by id when it has no name: " + lines.get(3).text().getString());
        }
        helper.succeed();
    }
}
