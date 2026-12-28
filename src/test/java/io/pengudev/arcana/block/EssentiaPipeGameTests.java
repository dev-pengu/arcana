package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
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

    /**
     * A full jar under a T, the way on round a corner to an aspect crystallizer, and a pump behind that keeps the
     * pipes full. With the T heading back toward the pump, it and the corner behind it used to hand the same essentia
     * back and forth forever, neither emptying to pick the way to the crystallizer.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void twoPipesDontHandEssentiaBackAndForthForever(GameTestHelper helper) {
        BlockPos source = new BlockPos(4, 2, 1);
        helper.setBlock(source, ArcanaBlocks.CREATIVE_JAR.get());
        at(helper, source, JarBlockEntity.class).setCreativeAspect(ArcanaAspects.AIR);
        helper.setBlock(source.above(), ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.UP));
        BlockPos behind = new BlockPos(4, 4, 1);
        BlockPos corner = new BlockPos(4, 5, 1);
        BlockPos tee = new BlockPos(5, 5, 1);
        for (BlockPos pipe : new BlockPos[] { behind, corner, tee, new BlockPos(6, 5, 1), new BlockPos(6, 4, 1) }) {
            helper.setBlock(pipe, ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get());
        }
        helper.setBlock(tee.below(), ArcanaBlocks.JAR.get());
        at(helper, tee.below(), JarBlockEntity.class).setContents(ArcanaAspects.AIR, JarBlockEntity.CAPACITY);
        BlockPos crystallizer = new BlockPos(7, 4, 1);
        helper.setBlock(crystallizer, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        at(helper, behind, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.AIR, 5, Direction.UP);
        at(helper, corner, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.AIR, 3, Direction.UP);
        at(helper, tee, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.AIR, 5, Direction.WEST);
        helper.succeedWhen(() -> check(helper,
                at(helper, crystallizer, AspectCrystallizerBlockEntity.class).getAmount() > 0,
                "essentia reaches the crystallizer"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPipeMetHeadOnTurnsAround(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, ArcanaBlocks.ESSENTIA_PIPE.get());
        EssentiaPipeBlockEntity pipe = at(helper, pos, EssentiaPipeBlockEntity.class);
        pipe.setContents(ArcanaAspects.AIR, 2, Direction.EAST);
        check(helper,
                pipe.receive(ArcanaAspects.AIR, 1, Direction.UP, false) == 1 && pipe.getTravel() == Direction.EAST,
                "from the side it keeps its way");
        check(helper, pipe.receive(ArcanaAspects.AIR, 1, Direction.WEST, false) == 1 &&
                pipe.getTravel() == Direction.WEST, "met head on it takes it and turns with it");
        helper.succeed();
    }

    /**
     * The same layout run until everything is full and clogged, then the crystallizer emptied: the pipes above the pump
     * used to face each other and refuse each other forever, so nothing moved again.
     */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void aFullNetworkFlowsAgainOnceThereIsRoom(GameTestHelper helper) {
        BlockPos source = new BlockPos(4, 2, 1);
        helper.setBlock(source, ArcanaBlocks.CREATIVE_JAR.get());
        at(helper, source, JarBlockEntity.class).setCreativeAspect(ArcanaAspects.AIR);
        helper.setBlock(source.above(), ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.UP));
        BlockPos tee = new BlockPos(5, 5, 1);
        for (BlockPos pipe : new BlockPos[] { new BlockPos(4, 4, 1), new BlockPos(4, 5, 1), tee, new BlockPos(6, 5, 1),
                new BlockPos(6, 4, 1) }) {
            helper.setBlock(pipe, ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get());
        }
        helper.setBlock(tee.below(), ArcanaBlocks.JAR.get());
        at(helper, tee.below(), JarBlockEntity.class).setContents(ArcanaAspects.AIR, JarBlockEntity.CAPACITY);
        BlockPos crystallizerPos = new BlockPos(7, 4, 1);
        helper.setBlock(crystallizerPos, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        AspectCrystallizerBlockEntity crystallizer = at(helper, crystallizerPos, AspectCrystallizerBlockEntity.class);
        crystallizer.setContents(ArcanaAspects.AIR, AspectCrystallizerBlockEntity.CAPACITY - 4);
        // Long enough to fill the crystallizer and every pipe, bouncing all over
        helper.runAfterDelay(400, () -> {
            check(helper, crystallizer.getAmount() == AspectCrystallizerBlockEntity.CAPACITY, "full first");
            crystallizer.setContents(ArcanaAspects.AIR, 0);
            helper.succeedWhen(() -> check(helper, crystallizer.getAmount() >= 10,
                    "flowing again, had " + crystallizer.getAmount()));
        });
    }

    /**
     * The state saved after the pump's filter was switched to water: the two pipes before the crystallizer hold air,
     * each heading for a dead end. The lower one always found room above it and the upper one room below, so they
     * swapped part of it forever, never emptying to pick the crystallizer.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void partlyMovedEssentiaFollowsThePartThatLeft(GameTestHelper helper) {
        BlockPos source = new BlockPos(4, 2, 1);
        helper.setBlock(source, ArcanaBlocks.CREATIVE_JAR.get());
        at(helper, source, JarBlockEntity.class).setCreativeAspect(ArcanaAspects.WATER);
        helper.setBlock(source.above(), ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.UP));
        at(helper, source.above(), EssentiaPumpBlockEntity.class).getInventory().setStackInSlot(
                EssentiaPumpBlockEntity.FILTER_SLOT, ArcanaItems.ASPECT_CRYSTAL.get().of(ArcanaAspects.WATER));
        BlockPos behind = new BlockPos(4, 4, 1);
        BlockPos corner = new BlockPos(4, 5, 1);
        BlockPos tee = new BlockPos(5, 5, 1);
        BlockPos top = new BlockPos(6, 5, 1);
        BlockPos last = new BlockPos(6, 4, 1);
        for (BlockPos pipe : new BlockPos[] { behind, corner, tee, top, last }) {
            helper.setBlock(pipe, ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get());
        }
        helper.setBlock(tee.below(), ArcanaBlocks.JAR.get());
        at(helper, tee.below(), JarBlockEntity.class).setContents(ArcanaAspects.AIR, JarBlockEntity.CAPACITY);
        BlockPos crystallizer = new BlockPos(7, 4, 1);
        helper.setBlock(crystallizer, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        at(helper, behind, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.WATER, 5, Direction.UP);
        at(helper, corner, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.WATER, 5, Direction.UP);
        at(helper, tee, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.WATER, 3, Direction.EAST);
        at(helper, top, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.AIR, 3, Direction.WEST);
        at(helper, last, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.AIR, 5, Direction.WEST);
        helper.succeedWhen(() -> check(helper,
                at(helper, crystallizer, AspectCrystallizerBlockEntity.class).getAmount() == 8,
                "all the air reaches the crystallizer"));
    }

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
