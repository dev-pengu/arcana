package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Essentia pipes, tier one. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class EssentiaPipeGameTests {

    private static final BlockPos LOW = new BlockPos(1, 2, 1);
    private static final BlockPos HIGH = LOW.above();

    private static EssentiaPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!(found instanceof EssentiaPipeBlockEntity pipe)) {
            throw new GameTestAssertException("no pipe at " + pos);
        }
        return pipe;
    }

    private static JarBlockEntity jar(GameTestHelper helper, BlockPos pos) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!(found instanceof JarBlockEntity jar)) {
            throw new GameTestAssertException("no jar at " + pos);
        }
        return jar;
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itJoinsPipesAndJarTopsOnly(GameTestHelper helper) {
        helper.setBlock(LOW, ArcanaBlocks.JAR.get());
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(HIGH.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(LOW.east().east(), ArcanaBlocks.JAR.get());
        helper.setBlock(LOW.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        BlockState high = helper.getBlockState(HIGH);
        check(helper, EssentiaPipeBlock.isConnected(high, Direction.DOWN), "joins the jar's top below");
        check(helper, EssentiaPipeBlock.isConnected(high, Direction.EAST), "joins the pipe beside");
        check(helper, !EssentiaPipeBlock.isConnected(high, Direction.WEST), "not open air");
        BlockState low = helper.getBlockState(LOW.east());
        check(helper, !EssentiaPipeBlock.isConnected(low, Direction.WEST) &&
                !EssentiaPipeBlock.isConnected(low, Direction.EAST), "not the sides of jars");
        check(helper, EssentiaPipeBlock.isConnected(low, Direction.UP), "joins the pipe above");
        helper.setBlock(HIGH.east(), Blocks.AIR);
        check(helper, !EssentiaPipeBlock.isConnected(helper.getBlockState(HIGH), Direction.EAST),
                "lets go when the pipe goes");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itHoldsAPipeFullOfOneAspect(GameTestHelper helper) {
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        EssentiaPipeBlockEntity pipe = pipe(helper, HIGH);
        EssentiaHandler side = pipe.getCapability(EssentiaHandler.CAPABILITY, Direction.WEST).orElseThrow(
                IllegalStateException::new);
        check(helper, side.insert(ArcanaAspects.FIRE, EssentiaPipeBlockEntity.CAPACITY + 3, false) ==
                EssentiaPipeBlockEntity.CAPACITY, "takes only a pipe full");
        check(helper, pipe.getTravel() == Direction.EAST, "travelling away from where it came in");
        check(helper, side.insert(ArcanaAspects.FIRE, 1, false) == 0, "no more when full");
        check(helper, side.extract(ArcanaAspects.FIRE, 1, false) == 0 && side.getAspects().isEmpty(),
                "nothing can be taken out");
        pipe.setContents(ArcanaAspects.FIRE, 1, Direction.EAST);
        check(helper, pipe.receive(ArcanaAspects.WATER, 1, Direction.EAST, false) == 0, "one aspect at a time");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void itGoesForwardThenDownIntoAJar(GameTestHelper helper) {
        helper.setBlock(LOW.east(), ArcanaBlocks.JAR.get());
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(HIGH.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        pipe(helper, HIGH).setContents(ArcanaAspects.FIRE, 2, Direction.EAST);
        helper.runAfterDelay(EssentiaPipeBlockEntity.STEP_TICKS + 1, () -> check(helper,
                pipe(helper, HIGH).isEmpty() && pipe(helper, HIGH.east()).getAmount() == 2,
                "a block on in 5 ticks"));
        helper.succeedWhen(() -> check(helper, jar(helper, LOW.east()).getAmount() == 2 &&
                pipe(helper, HIGH.east()).isEmpty(), "at the wall it goes down into the jar"));
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void whatAJarCannotTakeBouncesBack(GameTestHelper helper) {
        helper.setBlock(LOW, ArcanaBlocks.JAR.get());
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        jar(helper, LOW).setContents(ArcanaAspects.FIRE, 63);
        pipe(helper, HIGH).setContents(ArcanaAspects.FIRE, 2, Direction.DOWN);
        helper.runAfterDelay(EssentiaPipeBlockEntity.STEP_TICKS + 1, () -> {
            EssentiaPipeBlockEntity pipe = pipe(helper, HIGH);
            check(helper, jar(helper, LOW).getAmount() == 64, "the jar takes 1");
            check(helper, pipe.getAmount() == 1 && pipe.getTravel() == Direction.UP, "the other bounces back");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void withNowhereToGoItClogsUntilReleased(GameTestHelper helper) {
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        pipe(helper, HIGH).setContents(ArcanaAspects.FIRE, 2, Direction.NORTH);
        helper.runAfterDelay(EssentiaPipeBlockEntity.STEP_TICKS + 1, () -> {
            EssentiaPipeBlockEntity pipe = pipe(helper, HIGH);
            check(helper, pipe.isClogged() && pipe.getAmount() == 2, "clogged, holding its essentia");
            Player player = helper.makeMockSurvivalPlayer();
            player.setShiftKeyDown(true);
            BlockPos pos = helper.absolutePos(HIGH);
            helper.getBlockState(HIGH).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            check(helper, pipe.isEmpty() && !pipe.isClogged(), "sneaking with an empty hand releases it");
            check(helper, helper.getBlockState(HIGH.above()).is(TaintedGoo.block(GooForm.GAS)),
                    "as goo above the pipe");
            clearGoo(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aClogClearsWhenStorageIsAdded(GameTestHelper helper) {
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        pipe(helper, HIGH).setContents(ArcanaAspects.ORDER, 2, Direction.NORTH);
        helper.runAfterDelay(EssentiaPipeBlockEntity.STEP_TICKS + 1, () -> {
            check(helper, pipe(helper, HIGH).isClogged(), "clogged");
            helper.setBlock(LOW, ArcanaBlocks.JAR.get());
        });
        helper.succeedWhen(() -> check(helper, jar(helper, LOW).getAmount() == 2 &&
                !pipe(helper, HIGH).isClogged(), "flows into the jar put under it"));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aPressurizedJarFeedsAnotherThroughPipes(GameTestHelper helper) {
        helper.setBlock(LOW, ArcanaBlocks.PRESSURE_JAR.get());
        helper.setBlock(LOW.east(), ArcanaBlocks.JAR.get());
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(HIGH.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        jar(helper, LOW).setContents(ArcanaAspects.WATER, 6);
        helper.succeedWhen(() -> check(helper, jar(helper, LOW).isEmpty() &&
                jar(helper, LOW.east()).getAmount() == 6,
                "all 6 water moved across, got " +
                        jar(helper, LOW.east()).getAmount()));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void breakingItReleasesItsEssentia(GameTestHelper helper) {
        helper.setBlock(HIGH, ArcanaBlocks.ESSENTIA_PIPE.get());
        pipe(helper, HIGH).setContents(ArcanaAspects.FIRE, 2, Direction.NORTH);
        helper.setBlock(HIGH, Blocks.AIR);
        check(helper, helper.getBlockState(HIGH).getBlock() instanceof TaintedGooBlock, "goo where it stood");
        clearGoo(helper);
        helper.succeed();
    }

    private static void clearGoo(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(LOW.offset(-3, -1, -3), LOW.offset(3, 8, 3))) {
            if (helper.getBlockState(pos).getBlock() instanceof TaintedGooBlock) {
                helper.setBlock(pos, Blocks.AIR);
            }
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
