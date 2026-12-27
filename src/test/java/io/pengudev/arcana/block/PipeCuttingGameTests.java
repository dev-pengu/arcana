package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaWandItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Cutting pipe joins with a casting device, and rejoining them. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PipeCuttingGameTests {

    private static final BlockPos LEFT = new BlockPos(1, 2, 1);
    private static final BlockPos RIGHT = LEFT.east();

    /** Clicks a pipe with a wand: near the end of an arm, as {@code arm}, or on the bare centre toward a side. */
    private static void wand(GameTestHelper helper, BlockPos pos, Direction toward, boolean onArm, boolean sneaking) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setShiftKeyDown(sneaking);
        ItemStack wand = new ItemStack(ArcanaWandItems.WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 at = Vec3.atCenterOf(absolute).relative(toward, onArm ? 0.4 : 3 / 16.0);
        Direction face = !onArm ? toward : toward.getAxis().isHorizontal() ? Direction.UP : Direction.NORTH;
        wand.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, face, absolute, false)));
    }

    private static boolean joined(GameTestHelper helper, BlockPos pos, Direction side) {
        return BaseEssentiaPipeBlock.isConnected(helper.getBlockState(pos), side);
    }

    private static void twoPipes(GameTestHelper helper, Block block) {
        helper.setBlock(LEFT, block);
        helper.setBlock(RIGHT, block);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void clickingAnArmPartsTwoPipesAndTheCentreRejoinsThem(GameTestHelper helper) {
        twoPipes(helper, ArcanaBlocks.ESSENTIA_PIPE.get());
        check(helper, joined(helper, LEFT, Direction.EAST), "joined to start with");
        wand(helper, LEFT, Direction.EAST, true, false);
        check(helper, !joined(helper, LEFT, Direction.EAST) && !joined(helper, RIGHT, Direction.WEST),
                "parted on both sides");
        check(helper, helper.getBlockState(LEFT).is(ArcanaBlocks.ESSENTIA_PIPE.get()),
                "an arm click doesn't turn it into a window pipe");
        wand(helper, RIGHT, Direction.WEST, false, false);
        check(helper, joined(helper, LEFT, Direction.EAST) && joined(helper, RIGHT, Direction.WEST),
                "the other pipe's centre rejoins them");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCentreStillMakesAWindowPipeAndKeepsTheCut(GameTestHelper helper) {
        twoPipes(helper, ArcanaBlocks.ESSENTIA_PIPE.get());
        wand(helper, LEFT, Direction.EAST, true, false);
        wand(helper, LEFT, Direction.UP, false, false);
        check(helper, helper.getBlockState(LEFT).is(ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get()),
                "a centre click with nothing there converts it");
        check(helper, !joined(helper, LEFT, Direction.EAST) && !joined(helper, RIGHT, Direction.WEST),
                "still parted");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aNewPipeBesideACutSideStaysApart(GameTestHelper helper) {
        helper.setBlock(LEFT, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(LEFT.above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        wand(helper, LEFT, Direction.UP, true, false);
        helper.setBlock(LEFT.above(), net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(LEFT.above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        check(helper, !joined(helper, LEFT.above(), Direction.DOWN), "the cut stays with the pipe");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCutSideTurnsAwayJarsAndMachines(GameTestHelper helper) {
        helper.setBlock(LEFT, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(LEFT.below(), ArcanaBlocks.JAR.get());
        check(helper, joined(helper, LEFT, Direction.DOWN), "joins the jar to start with");
        wand(helper, LEFT, Direction.DOWN, true, false);
        check(helper, !joined(helper, LEFT, Direction.DOWN), "parted from the jar");
        EssentiaHandler side = helper.getBlockEntity(LEFT)
                .getCapability(EssentiaHandler.CAPABILITY, Direction.DOWN).orElseThrow(IllegalStateException::new);
        check(helper, side.insert(ArcanaAspects.FIRE, 2, false) == 0, "takes nothing in on that side");
        check(helper, ((EssentiaPipeBlockEntity) helper.getBlockEntity(LEFT)).isEmpty(), "still empty");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void advancedPipesCutWithAWandAndExtractSneaking(GameTestHelper helper) {
        helper.setBlock(LEFT, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        helper.setBlock(LEFT.below(), ArcanaBlocks.JAR.get());
        wand(helper, LEFT, Direction.DOWN, true, true);
        check(helper, AdvancedEssentiaPipeBlock.isExtracting(helper.getBlockState(LEFT), Direction.DOWN),
                "sneaking toggles extract");
        wand(helper, LEFT, Direction.DOWN, true, false);
        check(helper, !joined(helper, LEFT, Direction.DOWN) &&
                !AdvancedEssentiaPipeBlock.isExtracting(helper.getBlockState(LEFT), Direction.DOWN),
                "a plain click cuts it, and extracting stops");
        wand(helper, LEFT, Direction.DOWN, false, false);
        check(helper, joined(helper, LEFT, Direction.DOWN), "the centre rejoins it");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
