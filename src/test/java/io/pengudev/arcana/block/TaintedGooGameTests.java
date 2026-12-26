package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaMobEffects;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.common.wand.VisCosts;
import io.pengudev.arcana.config.module.TaintConfig;
import io.pengudev.arcana.integration.probe.BlockProbe;
import io.pengudev.arcana.integration.probe.ProbeText;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tainted goo: gas rising and liquid sinking, breaking what water breaks, passing through liquids and each other,
 * spreading and leaving the world; and wasted aspects turning into it. Each test that moves goo is its own batch and
 * clears its area when it passes: the template is a single block, so goo and ceilings would otherwise reach into the
 * tests around it, or be left for the next batch at the same spot.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class TaintedGooGameTests {

    private static final int FLOOR_Y = 2;
    private static final int CEILING_Y = 7;
    private static final BlockPos CENTER = new BlockPos(3, FLOOR_Y, 3);
    private static final int FULL = TaintedGooBlock.MAX_UNITS;

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static TaintedGooBlock block(GooForm form) {
        return TaintedGoo.block(form);
    }

    private static BlockState goo(GooForm form, int units) {
        return block(form).defaultBlockState().setValue(TaintedGooBlock.UNITS, units);
    }

    private static int unitsAt(GameTestHelper helper, GooForm form, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        return state.is(block(form)) ? state.getValue(TaintedGooBlock.UNITS) : 0;
    }

    /** Builds a stone plane 7 by 7 around the center, wider than goo spreads. */
    private static void plane(GameTestHelper helper, int y) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
        }
    }

    /** Clears everything the tests build, from the floor to the ceiling, and the items dropped. */
    private static void cleanUp(GameTestHelper helper) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                for (int y = FLOOR_Y; y <= CEILING_Y; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        helper.killAllEntities();
    }

    /**
     * Checks that all the goo of a form lies in one layer, as many units as there were, spread no further than it
     * should from the center.
     */
    private static void checkSettled(GameTestHelper helper, GooForm form, int y, int expectedUnits) {
        int total = 0;
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                for (int at = FLOOR_Y; at <= CEILING_Y; at++) {
                    BlockPos pos = new BlockPos(x, at, z);
                    int units = unitsAt(helper, form, pos);
                    if (units == 0) {
                        continue;
                    }
                    check(helper, at == y, "goo left out of its layer at " + pos);
                    int distance = Math.abs(x - CENTER.getX()) + Math.abs(z - CENTER.getZ());
                    check(helper, distance <= TaintedGooBlock.MAX_SPREAD, "goo spread too far, to " + pos);
                    total += units;
                }
            }
        }
        checkEquals(helper, expectedUnits, total, "units of goo");
    }

    // Gas

    @GameTest(template = "empty", timeoutTicks = 200, batch = "tainted_goo_gasRisesToTheCeilingAndSpreads")
    public static void gasRisesToTheCeilingAndSpreadsUnderIt(GameTestHelper helper) {
        plane(helper, CEILING_Y);
        helper.setBlock(CENTER, goo(GooForm.GAS, FULL));
        helper.runAfterDelay(180, () -> {
            checkSettled(helper, GooForm.GAS, CEILING_Y - 1, FULL);
            check(helper, unitsAt(helper, GooForm.GAS, CENTER.atY(CEILING_Y - 1)) < FULL,
                    "spread out into a thin sheet");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 900, batch = "tainted_goo_gasSpreadsOnlyTwoBlocks")
    public static void gasSpreadsOnlyTwoBlocksAndThickens(GameTestHelper helper) {
        plane(helper, CEILING_Y);
        for (int y = CEILING_Y - 3; y < CEILING_Y; y++) {
            helper.setBlock(CENTER.atY(y), goo(GooForm.GAS, FULL));
        }
        helper.runAfterDelay(800, () -> {
            checkSettled(helper, GooForm.GAS, CEILING_Y - 1, 3 * FULL);
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "tainted_goo_gasBreaksWhatWaterBreaks")
    public static void gasBreaksWhatWaterBreaks(GameTestHelper helper) {
        plane(helper, CEILING_Y);
        BlockPos torch = CENTER.above(2);
        helper.setBlock(torch.east(), Blocks.STONE);
        helper.setBlock(torch, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST));
        helper.setBlock(CENTER, goo(GooForm.GAS, FULL));
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.WALL_TORCH, torch);
            helper.assertItemEntityPresent(Items.TORCH, torch, 2.0);
            helper.assertBlockPresent(Blocks.STONE, torch.east());
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "tainted_goo_gasBubblesUpThroughWater")
    public static void gasBubblesUpThroughWaterWithoutLosingAny(GameTestHelper helper) {
        // A glass tube with two blocks of water and the goo at its bottom, under a ceiling it rises out to.
        plane(helper, CEILING_Y);
        BlockPos bottom = CENTER.above();
        helper.setBlock(CENTER, Blocks.GLASS);
        for (int y = 0; y <= 2; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.setBlock(bottom.above(y).relative(side), Blocks.GLASS);
            }
        }
        helper.setBlock(bottom, goo(GooForm.GAS, FULL));
        helper.setBlock(bottom.above(1), Blocks.WATER);
        helper.setBlock(bottom.above(2), Blocks.WATER);
        helper.succeedWhen(() -> {
            for (int y = 0; y <= 1; y++) {
                BlockPos pos = bottom.above(y);
                check(helper, helper.getBlockState(pos).getFluidState().isSourceOfType(Fluids.WATER),
                        "water sank to " + pos);
            }
            for (int y = 0; y <= 2; y++) {
                helper.assertBlockNotPresent(block(GooForm.GAS), bottom.above(y));
            }
            check(helper, unitsAt(helper, GooForm.GAS, bottom.atY(CEILING_Y - 1)) > 0,
                    "rose out of the water to the ceiling");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "tainted_goo_gasDriftsOffAtTheTop")
    public static void gasDriftsOffAtTheTopOfTheWorld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos top = helper.absolutePos(CENTER).atY(level.getMaxBuildHeight() - 1);
        level.setBlock(top.below(2), goo(GooForm.GAS, FULL), Block.UPDATE_ALL);
        helper.runAfterDelay(40, () -> {
            for (int down = 0; down <= 2; down++) {
                check(helper, level.getBlockState(top.below(down)).isAir(), "goo still at " + top.below(down));
            }
            helper.succeed();
        });
    }

    // Liquid

    @GameTest(template = "empty", timeoutTicks = 200, batch = "tainted_goo_liquidSinksToTheFloorAndSpreads")
    public static void liquidSinksToTheFloorAndSpreadsOverIt(GameTestHelper helper) {
        plane(helper, FLOOR_Y);
        helper.setBlock(CENTER.atY(CEILING_Y - 1), goo(GooForm.LIQUID, FULL));
        helper.runAfterDelay(180, () -> {
            checkSettled(helper, GooForm.LIQUID, FLOOR_Y + 1, FULL);
            check(helper, unitsAt(helper, GooForm.LIQUID, CENTER.above()) < FULL, "spread out into a thin sheet");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "tainted_goo_liquidSinksThroughWater")
    public static void liquidSinksThroughWaterWithoutLosingAny(GameTestHelper helper) {
        // A glass tube on a glass floor with two blocks of water, and the goo above it.
        BlockPos bottom = CENTER.above();
        helper.setBlock(CENTER, Blocks.GLASS);
        for (int y = 0; y <= 2; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.setBlock(bottom.above(y).relative(side), Blocks.GLASS);
            }
        }
        helper.setBlock(bottom, Blocks.WATER);
        helper.setBlock(bottom.above(1), Blocks.WATER);
        helper.setBlock(bottom.above(2), goo(GooForm.LIQUID, FULL));
        helper.succeedWhen(() -> {
            checkEquals(helper, FULL, unitsAt(helper, GooForm.LIQUID, bottom), "goo at the bottom");
            for (int y = 1; y <= 2; y++) {
                BlockPos pos = bottom.above(y);
                check(helper, helper.getBlockState(pos).getFluidState().isSourceOfType(Fluids.WATER),
                        "water rose to " + pos);
            }
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "tainted_goo_gasAndLiquidPassEachOther")
    public static void gasAndLiquidPassEachOther(GameTestHelper helper) {
        // In a glass tube, so neither can spread around the other.
        plane(helper, FLOOR_Y);
        plane(helper, CEILING_Y);
        for (int y = FLOOR_Y + 1; y < CEILING_Y; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.setBlock(CENTER.atY(y).relative(side), Blocks.GLASS);
            }
        }
        helper.setBlock(CENTER.atY(FLOOR_Y + 1), goo(GooForm.GAS, FULL));
        helper.setBlock(CENTER.atY(FLOOR_Y + 2), goo(GooForm.LIQUID, FULL));
        helper.succeedWhen(() -> {
            checkEquals(helper, FULL, unitsAt(helper, GooForm.GAS, CENTER.atY(CEILING_Y - 1)), "gas at the top");
            checkEquals(helper, FULL, unitsAt(helper, GooForm.LIQUID, CENTER.atY(FLOOR_Y + 1)),
                    "liquid at the bottom");
            cleanUp(helper);
        });
    }

    // Wasted aspects

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aspectsTakeTheFormOfTheirPrimals(GameTestHelper helper) {
        checkEquals(helper, GooForm.GAS, ArcanaAspects.AIR.gooForm(), "air");
        checkEquals(helper, GooForm.GAS, ArcanaAspects.FIRE.gooForm(), "fire");
        checkEquals(helper, GooForm.GAS, ArcanaAspects.ORDER.gooForm(), "order");
        checkEquals(helper, GooForm.GAS, ArcanaAspects.CHAOS.gooForm(), "chaos");
        checkEquals(helper, GooForm.LIQUID, ArcanaAspects.EARTH.gooForm(), "earth");
        checkEquals(helper, GooForm.LIQUID, ArcanaAspects.WATER.gooForm(), "water");
        checkEquals(helper, GooForm.LIQUID, ArcanaAspects.LIFE.gooForm(), "life, water and earth");
        checkEquals(helper, GooForm.GAS, ArcanaAspects.ICE.gooForm(), "ice, fire and chaos");
        checkEquals(helper, GooForm.GAS, ArcanaAspects.CRYSTAL.gooForm(), "crystal, order and earth, evenly split");
        checkEquals(helper, 1, GooForm.primalCount(ArcanaAspects.FIRE), "primals in fire");
        checkEquals(helper, 2, GooForm.primalCount(ArcanaAspects.ICE), "primals in ice");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aHundredPrimalPointsMakeABlock(GameTestHelper helper) {
        checkEquals(helper, 0, TaintedGoo.units(0), "units from nothing");
        checkEquals(helper, 1, TaintedGoo.units(0.5F), "units from half a point");
        checkEquals(helper, 1, TaintedGoo.units(1), "units from 1 point");
        checkEquals(helper, 1, TaintedGoo.units(6.25F), "units from 6.25 points");
        checkEquals(helper, 2, TaintedGoo.units(6.5F), "units from 6.5 points");
        checkEquals(helper, FULL, TaintedGoo.units(100), "units from 100 points");
        Map<GooForm, Float> points = TaintedGoo.primalPoints(AspectList.of(new AspectStack(ArcanaAspects.ICE, 10),
                new AspectStack(ArcanaAspects.FIRE, 5), new AspectStack(ArcanaAspects.EARTH, 3)));
        checkEquals(helper, 25.0F, points.get(GooForm.GAS), "gas points, ice counting twice");
        checkEquals(helper, 3.0F, points.get(GooForm.LIQUID), "liquid points");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_releasingAspects")
    public static void releasingAspectsPlacesGooOfEachForm(GameTestHelper helper) {
        BlockPos at = CENTER.above();
        int placed = TaintedGoo.release(helper.getLevel(), helper.absolutePos(at), AspectList.of(
                new AspectStack(ArcanaAspects.FIRE, 150), new AspectStack(ArcanaAspects.EARTH, 50)));
        checkEquals(helper, 24 + 8, placed, "units placed");
        checkEquals(helper, FULL, unitsAt(helper, GooForm.GAS, at), "gas where released");
        checkEquals(helper, 8, unitsAt(helper, GooForm.GAS, at.above()), "the rest of the gas above it");
        checkEquals(helper, 8, unitsAt(helper, GooForm.LIQUID, at.above(2)), "liquid above the gas");
        cleanUp(helper);
        helper.succeed();
    }

    // Effects on what touches it

    /** A one-block cell at the center, floored and roofed with stone and walled with glass, holding a still pig. */
    private static Pig pigInACell(GameTestHelper helper, BlockState goo) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(CENTER.above(), Blocks.STONE);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CENTER.relative(side), Blocks.GLASS);
        }
        helper.setBlock(CENTER, goo);
        return helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
    }

    private static void clearCell(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 60, batch = "tainted_goo_liquidGivesFluxFlu")
    public static void liquidGivesFluxFluWhileStoodIn(GameTestHelper helper) {
        Pig pig = pigInACell(helper, goo(GooForm.LIQUID, 7));
        helper.runAfterDelay(30, () -> {
            MobEffectInstance flu = pig.getEffect(ArcanaMobEffects.FLUX_FLU.get());
            check(helper, flu != null, "caught flux flu");
            checkEquals(helper, 1, flu.getAmplifier(), "level II from 7 units");
            check(helper, flu.getDuration() > 30 * 20 - 25, "kept topped up at 30 seconds, got " + flu.getDuration());
            check(helper, !pig.hasEffect(MobEffects.CONFUSION), "no nausea from liquid");
            checkEquals(helper, 7, unitsAt(helper, GooForm.LIQUID, CENTER), "units left");
            pig.discard();
            clearCell(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60, batch = "tainted_goo_gasGivesOneEffect")
    public static void gasGivesOneEffectAtATimeUsingAUnit(GameTestHelper helper) {
        Pig pig = pigInACell(helper, goo(GooForm.GAS, FULL));
        helper.runAfterDelay(30, () -> {
            MobEffectInstance flu = pig.getEffect(ArcanaMobEffects.FLUX_FLU.get());
            MobEffectInstance nausea = pig.getEffect(MobEffects.CONFUSION);
            check(helper, (flu == null) != (nausea == null), "caught one of flux flu and nausea");
            if (flu != null) {
                checkEquals(helper, 2, flu.getAmplifier(), "level III from 16 units");
                check(helper, flu.getDuration() <= 60 * 20 && flu.getDuration() > 60 * 20 - 40,
                        "60 seconds, not topped up, got " + flu.getDuration());
            } else {
                check(helper, nausea.getDuration() <= 20 * 20 && nausea.getDuration() > 20 * 20 - 40,
                        "4 seconds and 1 for each of 16 units, got " + nausea.getDuration());
            }
            checkEquals(helper, FULL - 1, unitsAt(helper, GooForm.GAS, CENTER), "a unit used, and only one");
            pig.discard();
            clearCell(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40, batch = "tainted_goo_thinGasDoesntTouch")
    public static void thinGasAboveAHeadDoesntTouchIt(GameTestHelper helper) {
        Pig pig = pigInACell(helper, goo(GooForm.GAS, 1));
        helper.runAfterDelay(20, () -> {
            check(helper, pig.getActiveEffects().isEmpty(), "a pixel of gas at the top of the block misses a pig");
            checkEquals(helper, 1, unitsAt(helper, GooForm.GAS, CENTER), "nothing used");
            pig.discard();
            clearCell(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fluxFluMakesCastingCostMore(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
        checkEquals(helper, 1.0F, VisCosts.fluxFluScale(pig), "well");
        pig.addEffect(new MobEffectInstance(ArcanaMobEffects.FLUX_FLU.get(), 100, 0));
        checkEquals(helper, 1.25F, VisCosts.fluxFluScale(pig), "level I");
        pig.removeAllEffects();
        pig.addEffect(new MobEffectInstance(ArcanaMobEffects.FLUX_FLU.get(), 100, 2));
        checkEquals(helper, 1.75F, VisCosts.fluxFluScale(pig), "level III");
        pig.discard();
        helper.succeed();
    }

    // Weathering

    private static TaintConfig chances(double gasDecay, double liquidDecay, double offGas) {
        TaintConfig config = new TaintConfig();
        config.gasDecayChance = gasDecay;
        config.liquidDecayChance = liquidDecay;
        config.liquidOffGasChance = offGas;
        return config;
    }

    /** Places goo at the center of a stone cell (a floor, a ceiling two above) and weathers it once. */
    private static void weatherOnce(GameTestHelper helper, BlockState goo, TaintConfig config) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(CENTER.above(2), Blocks.STONE);
        helper.setBlock(CENTER, goo);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER);
        ((TaintedGooBlock) goo.getBlock()).decay(level.getBlockState(pos), level, pos, level.getRandom(), config);
    }

    private static void finishWeathering(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.AIR);
        helper.setBlock(CENTER.above(2), Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_gasDecaysAUnit")
    public static void gasDecaysAUnit(GameTestHelper helper) {
        weatherOnce(helper, goo(GooForm.GAS, 3), chances(1, 0, 0));
        checkEquals(helper, 2, unitsAt(helper, GooForm.GAS, CENTER), "gas units");
        weatherOnce(helper, goo(GooForm.GAS, 1), chances(0, 1, 1));
        checkEquals(helper, 1, unitsAt(helper, GooForm.GAS, CENTER), "gas untouched by the liquid chances");
        weatherOnce(helper, goo(GooForm.GAS, 1), chances(1, 0, 0));
        check(helper, helper.getBlockState(CENTER).isAir(), "the last unit of gas gone");
        finishWeathering(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_liquidDecaysAUnit")
    public static void liquidDecaysAUnit(GameTestHelper helper) {
        weatherOnce(helper, goo(GooForm.LIQUID, 5), chances(0, 1, 0));
        checkEquals(helper, 4, unitsAt(helper, GooForm.LIQUID, CENTER), "liquid units");
        weatherOnce(helper, goo(GooForm.LIQUID, 1), chances(1, 0, 0));
        checkEquals(helper, 1, unitsAt(helper, GooForm.LIQUID, CENTER), "liquid untouched by the gas chance");
        finishWeathering(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_liquidGivesOffAUnitOfGas")
    public static void liquidGivesOffAUnitOfGas(GameTestHelper helper) {
        weatherOnce(helper, goo(GooForm.LIQUID, 5), chances(0, 0, 1));
        checkEquals(helper, 4, unitsAt(helper, GooForm.LIQUID, CENTER), "liquid left");
        checkEquals(helper, 1, unitsAt(helper, GooForm.GAS, CENTER.above()), "gas given off");
        finishWeathering(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_liquidDecaysAndGivesOffGasInOneTick")
    public static void liquidDecaysAndGivesOffGasInOneTick(GameTestHelper helper) {
        weatherOnce(helper, goo(GooForm.LIQUID, 3), chances(0, 1, 1));
        checkEquals(helper, 1, unitsAt(helper, GooForm.LIQUID, CENTER), "liquid left");
        checkEquals(helper, 1, unitsAt(helper, GooForm.GAS, CENTER.above()), "gas given off");
        weatherOnce(helper, goo(GooForm.LIQUID, 2), chances(0, 1, 1));
        checkEquals(helper, 1, unitsAt(helper, GooForm.LIQUID, CENTER), "decayed below 2 units, so no gas");
        finishWeathering(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_liquidGivesOffGasOnlyFromTwoUnitsUnderAir")
    public static void liquidGivesOffGasOnlyFromTwoUnitsUnderAir(GameTestHelper helper) {
        weatherOnce(helper, goo(GooForm.LIQUID, 1), chances(0, 0, 1));
        checkEquals(helper, 1, unitsAt(helper, GooForm.LIQUID, CENTER), "a single unit keeps itself");
        check(helper, helper.getBlockState(CENTER.above()).isAir(), "no gas from a single unit");
        helper.setBlock(CENTER.above(), Blocks.GLASS);
        weatherOnce(helper, goo(GooForm.LIQUID, 5), chances(0, 0, 1));
        checkEquals(helper, 5, unitsAt(helper, GooForm.LIQUID, CENTER), "liquid under glass keeps itself");
        helper.setBlock(CENTER.above(), Blocks.AIR);
        finishWeathering(helper);
    }

    // Probes

    @GameTest(template = "empty", timeoutTicks = 20, batch = "tainted_goo_probesFindGoo")
    public static void probesFindGooAndShowItsUnits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos gas = CENTER.above(2);
        helper.setBlock(gas.above(), Blocks.STONE);
        helper.setBlock(gas, goo(GooForm.GAS, 4));
        Vec3 below = Vec3.atCenterOf(helper.absolutePos(CENTER));
        Vec3 ceiling = Vec3.atBottomCenterOf(helper.absolutePos(gas.above()));

        BlockHitResult found = BlockProbe.gooAlong(level, below, ceiling);
        check(helper, found != null, "found gas on the way to the ceiling");
        checkEquals(helper, helper.absolutePos(gas), found.getBlockPos(), "the gas block");

        Vec3 underTheGas = ceiling.subtract(0, 1.0 - 4.0 / FULL + 0.1, 0);
        check(helper, BlockProbe.gooAlong(level, below, underTheGas) == null, "a look stopping short misses it");
        Vec3 beside = Vec3.atCenterOf(helper.absolutePos(gas.east()));
        check(helper, BlockProbe.gooAlong(level, beside.add(0, 0.4, 0), beside.add(-2, 0.4, 0)) != null,
                "a look sideways through the gas's pixels finds it");
        check(helper, BlockProbe.gooAlong(level, beside.add(0, -0.4, 0), beside.add(-2, -0.4, 0)) == null,
                "a look sideways under its pixels misses it");

        List<BlockProbe.Line> lines = BlockProbe.stateLines(helper.getBlockState(gas));
        checkEquals(helper, 1, lines.size(), "lines for goo");
        checkEquals(helper, ProbeText.GOO_UNITS.text(4, FULL), lines.get(0).text(), "the units line");
        check(helper, BlockProbe.stateLines(Blocks.STONE.defaultBlockState()).isEmpty(), "no lines for stone");

        helper.setBlock(gas.above(), Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }
}
