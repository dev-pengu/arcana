package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Jars, essentia pipes of both tiers and pumps stand in water and tainted goo: neither washes them away. Each flooding
 * test is
 * its own batch and clears its area, as the template is a single block.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidProofGameTests {

    private static final int FLOOR_Y = 1;

    private static List<Block> blocks() {
        return List.of(ArcanaBlocks.JAR.get(), ArcanaBlocks.VOID_JAR.get(), ArcanaBlocks.ESSENTIA_PIPE.get(),
                ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get(), ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get(),
                ArcanaBlocks.ESSENTIA_VALVE.get(), ArcanaBlocks.ESSENTIA_CONDUIT.get(),
                ArcanaBlocks.ESSENTIA_PUMP.get());
    }

    /** Lays a floor, stands each block in a row along x at z 1, and puts the given fluid beside each at z 2. */
    private static void flood(GameTestHelper helper, BlockState fluid) {
        List<Block> blocks = blocks();
        for (int x = 0; x < blocks.size(); x++) {
            for (int z = 0; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE);
            }
            helper.setBlock(new BlockPos(x, FLOOR_Y + 1, 1), blocks.get(x));
            helper.setBlock(new BlockPos(x, FLOOR_Y + 1, 2), fluid);
        }
    }

    private static void checkStanding(GameTestHelper helper) {
        List<Block> blocks = blocks();
        for (int x = 0; x < blocks.size(); x++) {
            helper.assertBlockPresent(blocks.get(x), new BlockPos(x, FLOOR_Y + 1, 1));
        }
    }

    private static void cleanUp(GameTestHelper helper) {
        for (int x = 0; x < blocks().size(); x++) {
            for (int z = 0; z <= 3; z++) {
                for (int y = FLOOR_Y; y <= FLOOR_Y + 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        helper.killAllEntities();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "fluid_proof_water")
    public static void waterDoesntWashThemAway(GameTestHelper helper) {
        flood(helper, Blocks.WATER.defaultBlockState());
        helper.runAfterDelay(60, () -> {
            checkStanding(helper);
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "fluid_proof_goo")
    public static void gooDoesntBreakThem(GameTestHelper helper) {
        flood(helper, TaintedGoo.block(GooForm.LIQUID).defaultBlockState()
                .setValue(TaintedGooBlock.UNITS, TaintedGooBlock.MAX_UNITS));
        helper.runAfterDelay(60, () -> {
            checkStanding(helper);
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void neitherFormOfGooCanBreakThem(GameTestHelper helper) {
        for (Block block : blocks()) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (TaintedGooBlock.canBreak(state)) {
                    helper.fail("goo can break " + state);
                }
            }
        }
        helper.succeed();
    }
}
