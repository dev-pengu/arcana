package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The crucible block. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CrucibleGameTests {

    private static final BlockPos CRUCIBLE = new BlockPos(1, 2, 1);

    /** Whether the shape covers the point, given in pixels. */
    private static boolean solidAt(VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(x / 16, y / 16, z / 16));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itIsAHollowPotOnLegs(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockState state = helper.getBlockState(CRUCIBLE);
        VoxelShape shape = state.getCollisionShape(helper.getLevel(), helper.absolutePos(CRUCIBLE),
                CollisionContext.empty());
        check(helper, !solidAt(shape, 8, 10, 8), "open inside");
        check(helper, solidAt(shape, 8, 3, 8), "a floor");
        check(helper, solidAt(shape, 1, 10, 8), "a wall");
        check(helper, !solidAt(shape, 8, 15.5, 8) && !solidAt(shape, 1, 15.5, 1), "15 pixels tall");
        check(helper, solidAt(shape, 1, 1, 1), "a leg at a corner");
        check(helper, !solidAt(shape, 8, 1, 1), "no leg between the corners");
        check(helper, !state.canOcclude(), "doesn't hide its neighbours' faces");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itDropsItselfWhenMinedWithAPickaxe(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockState state = helper.getBlockState(CRUCIBLE);
        BlockPos pos = helper.absolutePos(CRUCIBLE);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        check(helper, drops.size() == 1 && drops.get(0).is(ArcanaBlocks.CRUCIBLE.asItem()), "drops itself");
        check(helper, state.requiresCorrectToolForDrops(), "needs a pickaxe, as a cauldron does");
        check(helper, state.is(BlockTags.MINEABLE_WITH_PICKAXE), "mined with a pickaxe");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itKeepsItsContentsInABlockEntity(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        check(helper, helper.getBlockEntity(CRUCIBLE) instanceof CrucibleBlockEntity, "has a crucible block entity");
        CrucibleBlockEntity crucible = (CrucibleBlockEntity) helper.getBlockEntity(CRUCIBLE);
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE), helper.getBlockState(CRUCIBLE),
                crucible.saveWithFullMetadata());
        check(helper, loaded instanceof CrucibleBlockEntity, "loads back as a crucible");
        check(helper, crucible.getUpdatePacket() != null, "sends its contents to clients");
        check(helper, helper.getBlockState(CRUCIBLE).getRenderShape() == RenderShape.MODEL, "drawn from its model");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void bucketsFillAndEmptyIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, !full(helper) && player.getMainHandItem().is(Items.BUCKET), "nothing to take from it empty");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, full(helper), "a water bucket fills it");
        check(helper, player.getMainHandItem().is(Items.BUCKET), "leaves an empty bucket");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "won't take a second bucket");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, !full(helper), "an empty bucket takes the water");
        check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "and comes back full");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fireSoulFireAndLavaSourcesHeatIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockPos crucible = helper.absolutePos(CRUCIBLE);
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "nothing under it: not heated");
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "fire heats it");
        helper.setBlock(CRUCIBLE.below(2), Blocks.SOUL_SOIL);
        helper.setBlock(CRUCIBLE.below(), Blocks.SOUL_FIRE);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "soul fire heats it");
        helper.setBlock(CRUCIBLE.below(), Blocks.LAVA);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "a lava source heats it");
        helper.setBlock(CRUCIBLE.below(), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "flowing lava doesn't");
        helper.setBlock(CRUCIBLE.below(), Blocks.MAGMA_BLOCK);
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "a magma block doesn't");
        helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void waterOverFireBoilsAfterTheBoilTime(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.FULL, true));
        long start = helper.getTick();
        helper.runAfterDelay(boilTicks - 5, () -> check(helper, !crucible(helper).isBoiling(),
                "not boiling before the boil time"));
        helper.succeedWhen(() -> {
            helper.assertTrue(crucible(helper).isBoiling(), "boiling");
            check(helper, helper.getTick() - start >= boilTicks - 1, "boiled too soon");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void itNeedsWaterToBoil(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        helper.runAfterDelay(boilTicks + 10, () -> {
            check(helper, !crucible(helper).isBoiling() && crucible(helper).getHeatLevel() == 0, "an empty pot stays cold");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void offTheHeatItStopsBoilingAndCools(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.FULL, true));
        helper.runAfterDelay(boilTicks + 5, () -> {
            check(helper, crucible(helper).isBoiling(), "boiling over the fire");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
        });
        helper.runAfterDelay(boilTicks + 10, () -> {
            check(helper, !crucible(helper).isBoiling(), "stops boiling off the heat");
            int heat = crucible(helper).getHeatLevel();
            check(helper, heat < boilTicks && heat > 0, "cools gradually, " + heat);
            helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        });
        helper.runAfterDelay(boilTicks + 30, () -> {
            check(helper, crucible(helper).isBoiling(), "back on the fire, it soon boils again");
            Player player = helper.makeMockSurvivalPlayer();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(CRUCIBLE, player);
        });
        helper.runAfterDelay(boilTicks + 32, () -> {
            check(helper, !crucible(helper).isBoiling() && crucible(helper).getHeatLevel() == 0,
                    "emptying it loses the heat");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void itRemembersItsHeat(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.FULL, true));
        helper.runAfterDelay(boilTicks + 5, () -> {
            CrucibleBlockEntity crucible = crucible(helper);
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE),
                    helper.getBlockState(CRUCIBLE), crucible.saveWithFullMetadata());
            check(helper, loaded instanceof CrucibleBlockEntity copy && copy.isBoiling() &&
                    copy.getHeatLevel() == crucible.getHeatLevel(), "saves its heat and that it's boiling");
            check(helper, crucible.getUpdateTag().getBoolean("boiling"), "tells clients it's boiling");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void addonsCanFillItThroughTheApi(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        helper.setBlock(CRUCIBLE.east(), Blocks.CAULDRON);
        check(helper, ArcanaAPI.get().alchemy().getCrucible(helper.getLevel(), helper.absolutePos(CRUCIBLE.east())) ==
                null, "no crucible where there isn't one");
        Crucible crucible = ArcanaAPI.get().alchemy().getCrucible(helper.getLevel(), helper.absolutePos(CRUCIBLE));
        check(helper, crucible != null && !crucible.hasWater(), "finds the empty crucible");
        check(helper, crucible.fill(true) && !full(helper), "simulating a fill says it would, changing nothing");
        check(helper, crucible.fill(false) && full(helper) && crucible.hasWater(), "fills it");
        check(helper, !crucible.fill(true) && !crucible.fill(false), "won't fill it twice");
        check(helper, crucible.getBoilTicks() == CrucibleBlockEntity.boilTicks() && crucible.getHeatLevel() == 0 &&
                !crucible.isBoiling(), "cold, with the configured boil time");
        helper.succeed();
    }

    private static boolean full(GameTestHelper helper) {
        return helper.getBlockState(CRUCIBLE).getValue(CrucibleBlock.FULL);
    }

    private static CrucibleBlockEntity crucible(GameTestHelper helper) {
        return (CrucibleBlockEntity) helper.getBlockEntity(CRUCIBLE);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }
}
