package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.EssentiaConduitBlock;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaWindowPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Window pipes, valves and conduits. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class EssentiaControlPipeGameTests {

    /** A line of pipes: essentia starts in {@link #START}, travelling east through {@link #MIDDLE}. */
    private static final BlockPos START = new BlockPos(1, 3, 1);
    private static final BlockPos MIDDLE = START.east();
    private static final BlockPos END = MIDDLE.east();
    /** Under the end of the line, where essentia lands going straight on. */
    private static final BlockPos AHEAD = END.below();
    /** Under the middle, where a conduit facing down sends it. */
    private static final BlockPos UNDER = MIDDLE.below();

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    /** Uses a wand on a block as a player would, sneaking or not. */
    private static void useWand(GameTestHelper helper, BlockPos pos, boolean sneaking) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setShiftKeyDown(sneaking);
        ItemStack wand = new ItemStack(ArcanaWandItems.WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        BlockPos absolute = helper.absolutePos(pos);
        wand.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
    }

    /** Lays the line with a piece in the middle and a jar under each end, and starts 2 fire along it. */
    private static void line(GameTestHelper helper, BlockState middle) {
        helper.setBlock(AHEAD, ArcanaBlocks.JAR.get());
        helper.setBlock(UNDER, ArcanaBlocks.JAR.get());
        helper.setBlock(START, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, middle);
        helper.setBlock(END, ArcanaBlocks.ESSENTIA_PIPE.get());
    }

    private static void start(GameTestHelper helper) {
        at(helper, START, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.FIRE, 2, Direction.EAST);
    }

    private static int ahead(GameTestHelper helper) {
        return at(helper, AHEAD, JarBlockEntity.class).getAmount();
    }

    private static int under(GameTestHelper helper) {
        return at(helper, UNDER, JarBlockEntity.class).getAmount();
    }

    // Window pipes

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aWandMakesAPipeAWindowKeepingItsEssentia(GameTestHelper helper) {
        helper.setBlock(START, ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_PIPE.get());
        at(helper, START, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.ORDER, 2, Direction.NORTH);
        useWand(helper, START, false);
        check(helper, helper.getBlockState(START).is(ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get()), "a window pipe");
        EssentiaWindowPipeBlockEntity window = at(helper, START, EssentiaWindowPipeBlockEntity.class);
        check(helper, window.getAspect() == ArcanaAspects.ORDER && window.getAmount() == 2, "keeping its order");
        check(helper, EssentiaPipeBlock.isConnected(helper.getBlockState(START), Direction.EAST),
                "and its connections");
        check(helper, !(helper.getBlockState(START.above()).getBlock() instanceof TaintedGooBlock),
                "releasing nothing");
        useWand(helper, MIDDLE, true);
        check(helper, helper.getBlockState(MIDDLE).is(ArcanaBlocks.ESSENTIA_PIPE.get()), "not when sneaking");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aWandMakesAWindowPipeBasicAgainKeepingItsEssentia(GameTestHelper helper) {
        helper.setBlock(START, ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get());
        helper.setBlock(MIDDLE, ArcanaBlocks.ESSENTIA_PIPE.get());
        at(helper, START, EssentiaPipeBlockEntity.class).setContents(ArcanaAspects.ORDER, 2, Direction.NORTH);
        useWand(helper, START, true);
        check(helper, helper.getBlockState(START).is(ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get()), "not when sneaking");
        useWand(helper, START, false);
        check(helper, helper.getBlockState(START).is(ArcanaBlocks.ESSENTIA_PIPE.get()), "a basic pipe");
        EssentiaPipeBlockEntity pipe = at(helper, START, EssentiaPipeBlockEntity.class);
        check(helper, !(pipe instanceof EssentiaWindowPipeBlockEntity), "with a basic pipe's block entity");
        check(helper, pipe.getAspect() == ArcanaAspects.ORDER && pipe.getAmount() == 2, "keeping its order");
        check(helper, EssentiaPipeBlock.isConnected(helper.getBlockState(START), Direction.EAST),
                "and its connections");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void essentiaFlowsThroughAWindowPipe(GameTestHelper helper) {
        line(helper, ArcanaBlocks.ESSENTIA_WINDOW_PIPE.get().defaultBlockState());
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2, "through to the jar ahead"));
    }

    // Valves

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void anOpenValveLetsEssentiaThrough(GameTestHelper helper) {
        line(helper, ArcanaBlocks.ESSENTIA_VALVE.get().defaultBlockState());
        check(helper, EssentiaValveBlock.isOpen(helper.getBlockState(MIDDLE)), "valves start open");
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2, "through to the jar ahead"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aWandShutsAValve(GameTestHelper helper) {
        line(helper, ArcanaBlocks.ESSENTIA_VALVE.get().defaultBlockState());
        useWand(helper, MIDDLE, false);
        check(helper, !EssentiaValveBlock.isOpen(helper.getBlockState(MIDDLE)), "shut");
        start(helper);
        helper.runAfterDelay(30, () -> {
            check(helper, ahead(helper) == 0 && under(helper) == 0, "nothing gets past");
            check(helper, at(helper, START, EssentiaPipeBlockEntity.class).isClogged(), "the pipe before clogs");
            useWand(helper, MIDDLE, false);
        });
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2, "opened again, it flows"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void redstoneShutsAValve(GameTestHelper helper) {
        line(helper, ArcanaBlocks.ESSENTIA_VALVE.get().defaultBlockState());
        helper.setBlock(MIDDLE.north(), Blocks.REDSTONE_BLOCK);
        check(helper, !EssentiaValveBlock.isOpen(helper.getBlockState(MIDDLE)), "powered, it's shut");
        start(helper);
        helper.runAfterDelay(30, () -> {
            check(helper, ahead(helper) == 0, "nothing gets past");
            helper.setBlock(MIDDLE.north(), Blocks.AIR);
        });
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2, "unpowered, it flows"));
    }

    // Conduits

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void anIdleConduitIsAPipe(GameTestHelper helper) {
        line(helper, conduitFacingDown());
        start(helper);
        helper.succeedWhen(() -> check(helper, ahead(helper) == 2 && under(helper) == 0, "straight on"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aConduitTurnedOnSendsEssentiaItsWay(GameTestHelper helper) {
        line(helper, conduitFacingDown());
        useWand(helper, MIDDLE, false);
        check(helper, EssentiaConduitBlock.isActive(helper.getBlockState(MIDDLE)), "on");
        start(helper);
        helper.succeedWhen(() -> check(helper, under(helper) == 2 && ahead(helper) == 0, "down, not on"));
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aPoweredConduitSendsEssentiaItsWay(GameTestHelper helper) {
        line(helper, conduitFacingDown());
        helper.setBlock(MIDDLE.north(), Blocks.REDSTONE_BLOCK);
        check(helper, EssentiaConduitBlock.isActive(helper.getBlockState(MIDDLE)), "powered, it's on");
        start(helper);
        helper.succeedWhen(() -> check(helper, under(helper) == 2 && ahead(helper) == 0, "down, not on"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void sneakingWithAWandTurnsAConduit(GameTestHelper helper) {
        helper.setBlock(MIDDLE, conduitFacingDown());
        useWand(helper, MIDDLE, true);
        BlockState turned = helper.getBlockState(MIDDLE);
        check(helper, turned.getValue(EssentiaConduitBlock.FACING) == Direction.UP, "to face the next side");
        check(helper, !EssentiaConduitBlock.isActive(turned), "without turning it on");
        helper.succeed();
    }

    private static BlockState conduitFacingDown() {
        return ArcanaBlocks.ESSENTIA_CONDUIT.get().defaultBlockState().setValue(EssentiaConduitBlock.FACING,
                Direction.DOWN);
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
