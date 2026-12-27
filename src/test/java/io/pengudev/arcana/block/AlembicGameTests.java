package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.alchemy.AspectButtons;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.AthanorBlockEntity;
import io.pengudev.arcana.common.menu.AlembicMenu;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Alembics: filled by the athanor under them, locked to an aspect, pushing into pipes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlembicGameTests {

    private static final BlockPos ATHANOR = new BlockPos(2, 2, 2);

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    private static AthanorBlockEntity athanorWith(GameTestHelper helper, int alembics) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ATHANOR.get());
        for (int i = 1; i <= alembics; i++) {
            helper.setBlock(ATHANOR.above(i), ArcanaBlocks.ALEMBIC.get());
        }
        return at(helper, ATHANOR, AthanorBlockEntity.class);
    }

    private static AlembicBlockEntity alembic(GameTestHelper helper, int level) {
        return at(helper, ATHANOR.above(level), AlembicBlockEntity.class);
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theAthanorFillsItsAlembics(GameTestHelper helper) {
        AthanorBlockEntity athanor = athanorWith(helper, 1);
        athanor.setPool(ArcanaAspects.FIRE, 20);
        helper.succeedWhen(() -> {
            check(helper, alembic(helper, 1).getAspect() == ArcanaAspects.FIRE &&
                    alembic(helper, 1).getAmount() == 20, "all 20 fire moved up");
            check(helper, athanor.getPool().isEmpty(), "out of the pool");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void essentiaGoesToItsOwnAlembicThenLockedThenEmpty(GameTestHelper helper) {
        AthanorBlockEntity athanor = athanorWith(helper, 3);
        alembic(helper, 1).setContents(ArcanaAspects.WATER, 10);
        alembic(helper, 2).setFilter(ArcanaAspects.FIRE);
        athanor.setPool(ArcanaAspects.FIRE, 8);
        athanor.setPool(ArcanaAspects.EARTH, 8);
        athanor.setPool(ArcanaAspects.WATER, 8);
        helper.succeedWhen(() -> {
            check(helper, alembic(helper, 1).getAspect() == ArcanaAspects.WATER &&
                    alembic(helper, 1).getAmount() == 18, "water joins the water");
            check(helper, alembic(helper, 2).getAspect() == ArcanaAspects.FIRE &&
                    alembic(helper, 2).getAmount() == 8, "fire goes to the alembic locked to it");
            check(helper, alembic(helper, 3).getAspect() == ArcanaAspects.EARTH &&
                    alembic(helper, 3).getAmount() == 8, "earth takes the empty one");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void withNoRoomItStaysInThePool(GameTestHelper helper) {
        AthanorBlockEntity athanor = athanorWith(helper, 1);
        alembic(helper, 1).setContents(ArcanaAspects.WATER, 5);
        athanor.setPool(ArcanaAspects.FIRE, 8);
        helper.runAtTickTime(20, () -> {
            check(helper, athanor.poolAmount(ArcanaAspects.FIRE) == 8, "fire has nowhere to go");
            check(helper, alembic(helper, 1).getAmount() == 5, "the water alembic doesn't take it");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itLocksToWhatItHolds(GameTestHelper helper) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ALEMBIC.get());
        AlembicBlockEntity alembic = at(helper, ATHANOR, AlembicBlockEntity.class);
        check(helper, !alembic.toggleLock(), "nothing to lock to while empty");
        alembic.setContents(ArcanaAspects.FIRE, 5);
        check(helper, !alembic.setFilter(ArcanaAspects.WATER), "no filter set while it holds essentia");
        check(helper, alembic.toggleLock() && alembic.getFilter() == ArcanaAspects.FIRE, "locks to fire");
        alembic.setContents(ArcanaAspects.FIRE, 0);
        check(helper, alembic.room(ArcanaAspects.WATER) == 0 &&
                alembic.room(ArcanaAspects.FIRE) == AlembicBlockEntity.CAPACITY, "empty, it still takes only fire");
        check(helper, alembic.toggleLock() && !alembic.isLocked(), "unlocks");
        check(helper, alembic.setFilter(ArcanaAspects.WATER) && alembic.getFilter() == ArcanaAspects.WATER,
                "an empty, unlocked alembic takes a filter");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itsScreenLocksItAndTakesAFilter(GameTestHelper helper) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ALEMBIC.get());
        AlembicBlockEntity alembic = at(helper, ATHANOR, AlembicBlockEntity.class);
        Player player = helper.makeMockSurvivalPlayer();
        AlembicMenu menu = new AlembicMenu(0, player.getInventory(), alembic);
        check(helper, menu.takesFilter(), "empty and unlocked: takes a filter");
        check(helper, menu.clickMenuButton(player, AlembicMenu.filterButton(ArcanaAspects.WATER)) &&
                alembic.getFilter() == ArcanaAspects.WATER, "a dropped aspect locks it");
        check(helper, menu.filter() == ArcanaAspects.WATER && !menu.takesFilter(), "the screen sees the lock");
        check(helper, menu.clickMenuButton(player, AlembicMenu.TOGGLE_LOCK_BUTTON) && !alembic.isLocked(),
                "clicking unlocks it");
        alembic.setContents(ArcanaAspects.FIRE, 12);
        check(helper, menu.aspect() == ArcanaAspects.FIRE && menu.amount() == 12, "the screen sees the fire");
        menu.clickMenuButton(player, AlembicMenu.filterButton(ArcanaAspects.WATER));
        check(helper, !alembic.isLocked(), "no filter from a viewer while it holds essentia");
        menu.clickMenuButton(player, AlembicMenu.TOGGLE_LOCK_BUTTON);
        check(helper, alembic.getFilter() == ArcanaAspects.FIRE, "clicking locks it to its fire");
        check(helper, !menu.clickMenuButton(player, -5), "no such button");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aspectButtonsNumberEveryAspect(GameTestHelper helper) {
        for (Aspect aspect : AspectButtons.all()) {
            check(helper, AspectButtons.byIndex(AspectButtons.indexOf(aspect)) == aspect, "round trip " + aspect.id());
        }
        check(helper, AspectButtons.indexOf(Aspect.EMPTY) < 0 && AspectButtons.byIndex(-1) == null &&
                AspectButtons.byIndex(AspectButtons.all().size()) == null, "nothing outside them");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void itJoinsPipesOnItsSidesAndPushesIntoThem(GameTestHelper helper) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ALEMBIC.get());
        helper.setBlock(ATHANOR.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(ATHANOR.above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(ATHANOR.east().east(), ArcanaBlocks.JAR.get());
        helper.setBlock(ATHANOR.east().above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(ATHANOR.east().east().above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        check(helper, BaseEssentiaPipeBlock.isConnected(helper.getBlockState(ATHANOR.east()), Direction.WEST),
                "a pipe beside it joins it");
        check(helper, !BaseEssentiaPipeBlock.isConnected(helper.getBlockState(ATHANOR.above()), Direction.DOWN),
                "a pipe above it doesn't");
        AlembicBlockEntity alembic = at(helper, ATHANOR, AlembicBlockEntity.class);
        alembic.setContents(ArcanaAspects.FIRE, 10);
        helper.succeedWhen(() -> check(helper, alembic.getAmount() < 10, "it pushed fire into the pipe"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void nothingButItsAthanorFillsIt(GameTestHelper helper) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ALEMBIC.get());
        AlembicBlockEntity alembic = at(helper, ATHANOR, AlembicBlockEntity.class);
        EssentiaHandler side = alembic.getCapability(EssentiaHandler.CAPABILITY, Direction.NORTH)
                .orElseThrow(IllegalStateException::new);
        check(helper, side.insert(ArcanaAspects.FIRE, 5, false) == 0, "pipes can't put essentia in");
        check(helper, !alembic.getCapability(EssentiaHandler.CAPABILITY, Direction.UP).isPresent() &&
                !alembic.getCapability(EssentiaHandler.CAPABILITY, Direction.DOWN).isPresent(),
                "nothing on its top or bottom");
        alembic.setContents(ArcanaAspects.FIRE, 5);
        check(helper, side.extract(ArcanaAspects.FIRE, 3, false) == 3 && alembic.getAmount() == 2,
                "they can take it out");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenItLetsItsEssentiaOutAsGoo(GameTestHelper helper) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ALEMBIC.get());
        at(helper, ATHANOR, AlembicBlockEntity.class).setContents(ArcanaAspects.FIRE, 10);
        helper.setBlock(ATHANOR, Blocks.AIR);
        check(helper, helper.getBlockState(ATHANOR).getBlock() instanceof TaintedGooBlock, "goo where it stood");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
