package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Vacuum jars drawing essentia through pipes. Each test lays a line of pipes with essentia starting at the west
 * end travelling east, a jar under the east end where it lands going straight on, and a branch north from the
 * middle with a jar under it, which it only reaches if something draws it there.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class VacuumJarGameTests {

    private static final BlockPos START = new BlockPos(1, 3, 1);
    private static final BlockPos MIDDLE = START.east();
    private static final BlockPos END = MIDDLE.east();
    private static final BlockPos AHEAD = END.below();
    private static final BlockPos BRANCH = MIDDLE.north();
    private static final BlockPos BRANCH_JAR = BRANCH.below();

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    private static void layout(GameTestHelper helper, Block branchJar, BlockState branch) {
        helper.setBlock(AHEAD, ArcanaBlocks.JAR.get());
        helper.setBlock(BRANCH_JAR, branchJar);
        helper.setBlock(START, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(END, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(BRANCH, branch);
    }

    private static void layout(GameTestHelper helper, Block branchJar) {
        layout(helper, branchJar, ArcanaBlocks.ESSENTIA_PIPE.get().defaultBlockState());
    }

    private static void start(GameTestHelper helper) {
        at(helper, START, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.FIRE, 2, Direction.EAST);
    }

    private static int ahead(GameTestHelper helper) {
        return at(helper, AHEAD, JarBlockEntity.class).getAmount();
    }

    private static int branch(GameTestHelper helper) {
        return at(helper, BRANCH_JAR, JarBlockEntity.class).getAmount();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void withoutAVacuumJarEssentiaGoesStraightOn(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.JAR.get());
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2 && branch(helper) == 0, "straight on"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aVacuumJarDrawsEssentiaDownItsBranch(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.VACUUM_JAR.get());
        start(helper);
        helper.succeedWhen(() -> check(helper, branch(helper) == 2 && ahead(helper) == 0, "into the vacuum jar"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aLabelledVacuumJarOnlyDrawsItsAspect(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.VACUUM_JAR.get());
        JarBlockEntity vacuum = at(helper, BRANCH_JAR, JarBlockEntity.class);
        vacuum.setContents(ArcanaAspects.WATER, 1);
        vacuum.applyLabel(Direction.SOUTH);
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2 && vacuum.getAmount() == 1,
                "fire passes a jar of water"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aFullVacuumJarDrawsNothing(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.VACUUM_JAR.get());
        at(helper, BRANCH_JAR, JarBlockEntity.class).setContents(ArcanaAspects.FIRE, 64);
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2, "straight on past a full jar"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aShutValveCutsOffAVacuumJar(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.VACUUM_JAR.get(),
                ArcanaBlocks.ESSENTIA_VALVE.get().defaultBlockState().setValue(EssentiaValveBlock.OPEN, false));
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2 && branch(helper) == 0, "straight on"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aVacuumJarCannotDrawBackThroughAPump(GameTestHelper helper) {
        // A pump on the branch facing back toward the line: essentia can't go through it to the jar
        layout(helper, ArcanaBlocks.VACUUM_JAR.get(), ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.SOUTH));
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2 && branch(helper) == 0, "straight on"));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void itFollowsTheLayoutAsItChanges(GameTestHelper helper) {
        layout(helper, ArcanaBlocks.JAR.get());
        helper.setBlock(BRANCH_JAR, ArcanaBlocks.VACUUM_JAR.get());
        start(helper);
        helper.succeedWhen(() -> check(helper, branch(helper) == 2, "a vacuum jar put in later draws it"));
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
