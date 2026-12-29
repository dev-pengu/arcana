package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaConduitBlock;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaWandItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Advanced pipes. Most tests lay a row of advanced pipes along x at {@link #ROW_Y}, with jars under them: the
 * source under the west end, extracted from, and targets under the others.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AdvancedPipeGameTests {

    private static final int ROW_Y = 3;
    private static final int JAR_Y = ROW_Y - 1;
    private static final BlockPos SOURCE = new BlockPos(0, JAR_Y, 1);

    private static BlockPos pipe(int x) {
        return new BlockPos(x, ROW_Y, 1);
    }

    private static BlockPos jarUnder(int x) {
        return new BlockPos(x, JAR_Y, 1);
    }

    private static JarBlockEntity jar(GameTestHelper helper, BlockPos pos) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!(found instanceof JarBlockEntity jar)) {
            throw new GameTestAssertException("no jar at " + pos);
        }
        return jar;
    }

    /** Jars first so the pipes join them, then a row of pipes from x = 0 to {@code length - 1}. */
    private static void row(GameTestHelper helper, int length) {
        for (int x = 0; x < length; x++) {
            helper.setBlock(pipe(x), ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        }
    }

    /** Uses a wand on a pipe sneaking, as extract mode is toggled, clicking near the end of one of its arms. */
    private static void useWandOnArm(GameTestHelper helper, BlockPos pos, Direction arm) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setShiftKeyDown(true);
        ItemStack wand = new ItemStack(ArcanaWandItems.WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 at = Vec3.atCenterOf(absolute).relative(arm, 0.4);
        Direction face = arm.getAxis().isHorizontal() ? Direction.UP : Direction.NORTH;
        wand.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, face, absolute, false)));
    }

    private static boolean extracting(GameTestHelper helper, BlockPos pos, Direction side) {
        return AdvancedEssentiaPipeBlock.isExtracting(helper.getBlockState(pos), side);
    }

    /** A source jar of 30 fire under the west end, extracted from. */
    private static JarBlockEntity source(GameTestHelper helper) {
        JarBlockEntity source = jar(helper, SOURCE);
        source.setContents(ArcanaAspects.FIRE, 30);
        useWandOnArm(helper, pipe(0), Direction.DOWN);
        check(helper, extracting(helper, pipe(0), Direction.DOWN), "extracting from the source");
        return source;
    }

    private static void jars(GameTestHelper helper, Block... under) {
        for (int x = 0; x < under.length; x++) {
            if (under[x] != null) {
                helper.setBlock(jarUnder(x), under[x]);
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itMovesEverythingToATargetAtOnce(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get(), null, ArcanaBlocks.JAR.get());
        row(helper, 3);
        JarBlockEntity source = source(helper);
        JarBlockEntity target = jar(helper, jarUnder(2));
        helper.succeedWhen(() -> check(helper, target.getAmount() == 30 && source.isEmpty(), "all 30 moved"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theNearestTargetComesFirst(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get(), ArcanaBlocks.JAR.get(), null, ArcanaBlocks.JAR.get());
        row(helper, 4);
        JarBlockEntity near = jar(helper, jarUnder(1));
        JarBlockEntity far = jar(helper, jarUnder(3));
        near.setContents(ArcanaAspects.FIRE, 60);
        source(helper);
        helper.succeedWhen(() -> check(helper, near.getAmount() == 64 && far.getAmount() == 26,
                "the near jar filled, the rest on to the far one"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void vacuumJarsComeFirst(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get(), ArcanaBlocks.JAR.get(), null, ArcanaBlocks.VACUUM_JAR.get());
        row(helper, 4);
        JarBlockEntity near = jar(helper, jarUnder(1));
        JarBlockEntity vacuum = jar(helper, jarUnder(3));
        source(helper);
        helper.succeedWhen(() -> check(helper, vacuum.getAmount() == 30 && near.isEmpty(), "all to the vacuum jar"));
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void withNowhereToGoNothingMovesAndNothingClogs(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get(), null, ArcanaBlocks.JAR.get());
        row(helper, 3);
        helper.setBlock(pipe(1), ArcanaBlocks.ESSENTIA_VALVE.get().defaultBlockState()
                .setValue(EssentiaValveBlock.OPEN, false));
        JarBlockEntity source = source(helper);
        JarBlockEntity target = jar(helper, jarUnder(2));
        helper.runAfterDelay(20, () -> {
            check(helper, source.getAmount() == 30 && target.isEmpty(), "a shut valve stops it, and it stays put");
            helper.setBlock(pipe(1), helper.getBlockState(pipe(1)).setValue(EssentiaValveBlock.OPEN, true));
        });
        helper.succeedWhen(() -> check(helper, target.getAmount() == 30, "opened, it all goes"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anActiveConduitIsPreferred(GameTestHelper helper) {
        // A conduit at x = 1 with the row going on east to a jar, and a short branch south to a nearer jar
        BlockPos branch = pipe(1).south();
        jars(helper, ArcanaBlocks.JAR.get(), null, null, ArcanaBlocks.JAR.get());
        helper.setBlock(branch.below(), ArcanaBlocks.JAR.get());
        row(helper, 4);
        helper.setBlock(pipe(1), ArcanaBlocks.ESSENTIA_CONDUIT.get().defaultBlockState()
                .setValue(EssentiaConduitBlock.FACING, Direction.EAST).setValue(EssentiaConduitBlock.ENABLED, true));
        helper.setBlock(branch, ArcanaBlocks.ADVANCED_ESSENTIA_PIPE.get());
        JarBlockEntity near = jar(helper, branch.below());
        JarBlockEntity far = jar(helper, jarUnder(3));
        source(helper);
        helper.succeedWhen(() -> check(helper, far.getAmount() == 30 && near.isEmpty(), "the conduit's way"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void storageBeingExtractedFromIsNoTarget(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get(), ArcanaBlocks.JAR.get());
        row(helper, 2);
        JarBlockEntity source = source(helper);
        JarBlockEntity other = jar(helper, jarUnder(1));
        other.setContents(ArcanaAspects.FIRE, 10);
        useWandOnArm(helper, pipe(1), Direction.DOWN);
        helper.runAfterDelay(10, () -> {
            check(helper, source.getAmount() == 30 && other.getAmount() == 10, "two sources trade nothing");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPressurizedJarFeedsTheNetwork(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.PRESSURE_JAR.get(), null, ArcanaBlocks.JAR.get());
        row(helper, 3);
        jar(helper, SOURCE).setContents(ArcanaAspects.FIRE, 8);
        JarBlockEntity target = jar(helper, jarUnder(2));
        helper.succeedWhen(() -> check(helper, target.getAmount() == 8, "pushed through to the jar"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aWandOnlyExtractsFromArmsFacingStorage(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get());
        row(helper, 2);
        useWandOnArm(helper, pipe(0), Direction.EAST);
        check(helper, !AdvancedEssentiaPipeBlock.isExtractingAny(helper.getBlockState(pipe(0))),
                "not toward another pipe");
        useWandOnArm(helper, pipe(0), Direction.DOWN);
        check(helper, extracting(helper, pipe(0), Direction.DOWN), "toward the jar");
        useWandOnArm(helper, pipe(0), Direction.DOWN);
        check(helper, !extracting(helper, pipe(0), Direction.DOWN), "and back off");
        useWandOnArm(helper, pipe(0), Direction.DOWN);
        helper.setBlock(SOURCE, Blocks.AIR);
        check(helper, !extracting(helper, pipe(0), Direction.DOWN), "the jar gone, extracting stops");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void advancedPipesHoldNothingAndOnlyExtractingOnesTick(GameTestHelper helper) {
        jars(helper, ArcanaBlocks.JAR.get());
        row(helper, 1);
        BlockState idle = helper.getBlockState(pipe(0));
        check(helper, ((AdvancedEssentiaPipeBlock) idle.getBlock()).getTicker(helper.getLevel(), idle,
                ArcanaBlockEntities.ADVANCED_ESSENTIA_PIPE.get()) == null,
                "an idle pipe doesn't tick");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
