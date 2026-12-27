package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.PipeTier;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Basic and advanced pipes keep apart; valves and conduits join the first they meet. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PipeTierGameTests {

    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);
    private static final BlockPos WEST = MIDDLE.west();
    private static final BlockPos EAST = MIDDLE.east();

    private static boolean joined(GameTestHelper helper, BlockPos pos, Direction side) {
        return BaseEssentiaPipeBlock.isConnected(helper.getBlockState(pos), side);
    }

    private static PipeTier tier(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(PipeTier.PROPERTY);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void basicAndAdvancedPipesDoNotJoin(GameTestHelper helper) {
        helper.setBlock(WEST, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        helper.setBlock(EAST, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        check(helper, !joined(helper, WEST, Direction.EAST) && !joined(helper, MIDDLE, Direction.WEST),
                "a basic and an advanced pipe stay apart");
        check(helper, joined(helper, MIDDLE, Direction.EAST) && joined(helper, EAST, Direction.WEST),
                "advanced pipes join each other");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void advancedPipesJoinStorage(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ArcanaBlocks.JAR.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        check(helper, joined(helper, MIDDLE, Direction.DOWN), "joins the jar's top");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aBasicPumpDoesNotJoinAnAdvancedPipe(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.EAST));
        helper.setBlock(EAST, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        check(helper, !joined(helper, MIDDLE, Direction.EAST) && !joined(helper, EAST, Direction.WEST), "apart");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aValveBelongsToTheFirstPipeItJoins(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_VALVE.get());
        check(helper, tier(helper, MIDDLE) == PipeTier.NONE, "alone, it belongs to neither");
        helper.setBlock(WEST, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        check(helper, tier(helper, MIDDLE) == PipeTier.ADVANCED, "joined to an advanced pipe, it's advanced");
        check(helper, joined(helper, MIDDLE, Direction.WEST) && joined(helper, WEST, Direction.EAST), "joined");
        helper.setBlock(EAST, ArcanaBlocks.ESSENTIA_PIPE.get());
        check(helper, !joined(helper, MIDDLE, Direction.EAST) && !joined(helper, EAST, Direction.WEST),
                "a basic pipe after can't join it");
        check(helper, tier(helper, MIDDLE) == PipeTier.ADVANCED, "still advanced");
        helper.setBlock(WEST, Blocks.AIR);
        check(helper, tier(helper, MIDDLE) == PipeTier.BASIC, "its advanced pipe gone, it takes the basic one");
        check(helper, joined(helper, MIDDLE, Direction.EAST), "and joins it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aConduitPlacedBetweenTiersTakesOne(GameTestHelper helper) {
        helper.setBlock(WEST, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(EAST, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_CONDUIT.get());
        PipeTier tier = tier(helper, MIDDLE);
        check(helper, tier != PipeTier.NONE, "belongs to one");
        check(helper, joined(helper, MIDDLE, Direction.WEST) != joined(helper, MIDDLE, Direction.EAST),
                "and joins only that one");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aValveLeftAloneBelongsToNeither(GameTestHelper helper) {
        helper.setBlock(WEST, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_VALVE.get());
        check(helper, tier(helper, MIDDLE) == PipeTier.BASIC, "basic beside a basic pipe");
        helper.setBlock(WEST, Blocks.AIR);
        check(helper, tier(helper, MIDDLE) == PipeTier.NONE, "alone again, neither");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
