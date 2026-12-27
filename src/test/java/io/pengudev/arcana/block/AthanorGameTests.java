package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.block.AthanorBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.AthanorBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.menu.AthanorMenu;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** The athanor digesting items into essentia. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AthanorGameTests {

    private static final BlockPos ATHANOR = new BlockPos(1, 2, 1);

    /** An athanor with {@code alembics} alembics on it. */
    private static AthanorBlockEntity place(GameTestHelper helper, int alembics) {
        helper.setBlock(ATHANOR, ArcanaBlocks.ATHANOR.get());
        for (int i = 1; i <= alembics; i++) {
            helper.setBlock(ATHANOR.above(i), ArcanaBlocks.ALEMBIC.get());
        }
        if (!(helper.getBlockEntity(ATHANOR) instanceof AthanorBlockEntity athanor)) {
            throw new GameTestAssertException("no athanor");
        }
        return athanor;
    }

    /** An athanor ready to work: an alembic, water, coal, and {@code input} to digest. */
    private static AthanorBlockEntity ready(GameTestHelper helper, ItemStack input) {
        AthanorBlockEntity athanor = place(helper, 1);
        athanor.addWater(AthanorBlockEntity.WATER_CAPACITY);
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.INPUT_SLOT, input);
        return athanor;
    }

    private static boolean lit(GameTestHelper helper) {
        return helper.getBlockState(ATHANOR).getValue(AthanorBlock.LIT);
    }

    private static <T> T capability(AthanorBlockEntity athanor,
                                    net.minecraftforge.common.capabilities.Capability<T> capability) {
        return athanor.getCapability(capability, Direction.NORTH).orElseThrow(IllegalStateException::new);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void withoutAnAlembicItDoesNothing(GameTestHelper helper) {
        AthanorBlockEntity athanor = ready(helper, new ItemStack(Items.IRON_INGOT));
        helper.setBlock(ATHANOR.above(), Blocks.AIR);
        helper.runAtTickTime(5, () -> {
            check(helper, !lit(helper) && athanor.getProgress() == 0, "unlit, no progress with no alembic");
            check(helper, athanor.getInventory().getStackInSlot(AthanorBlockEntity.FUEL_SLOT).is(Items.COAL),
                    "its fuel kept");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void withoutWaterItDoesNothing(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 1);
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT));
        helper.runAtTickTime(5, () -> {
            check(helper, !lit(helper), "unlit with no water");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itWorksWithUpToFiveAlembics(GameTestHelper helper) {
        check(helper, place(helper, 1).alembicCount() == 1, "one alembic");
        check(helper, place(helper, 7).alembicCount() == AthanorBlockEntity.MAX_ALEMBICS, "seven count as five");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void itDigestsAnItemIntoEssentia(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 2);
        AspectList aspects = ArcanaAPI.get().aspect().getAspectsForStack(iron);
        check(helper, !aspects.isEmpty(), "iron should have aspects for this test");
        AthanorBlockEntity athanor = ready(helper, iron);
        // Greatwood: +2 speed, so 200 ticks an item, at the base 70%
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.FILTER_SLOT,
                new ItemStack(ArcanaItems.GREATWOOD_FILTER.get()));
        helper.runAtTickTime(5, () -> check(helper, lit(helper) && athanor.getProgress() > 0, "lit and working"));
        helper.succeedWhen(() -> {
            check(helper, athanor.getInventory().getStackInSlot(AthanorBlockEntity.INPUT_SLOT).getCount() == 1,
                    "one iron digested");
            check(helper, athanor.getWater() == AthanorBlockEntity.WATER_CAPACITY - 100, "100 mB used");
            Map<Aspect, Integer> held = new HashMap<>(athanor.getPool());
            AlembicBlockEntity alembic = alembicAt(helper, 1);
            if (!alembic.isEmpty()) {
                held.merge(alembic.getAspect(), alembic.getAmount(), Integer::sum);
            }
            for (AspectStack stack : aspects) {
                int expected = (int) Math.floor(stack.getAmount() * 0.7F + 1.0E-4F);
                check(helper, held.getOrDefault(stack.getAspect(), 0) == expected,
                        stack.getAspect().id() + ": " + held.get(stack.getAspect()) + ", not " + expected);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void filtersSetEfficiencyAndSpeed(GameTestHelper helper) {
        check(helper, Math.abs(AthanorBlockEntity.efficiency(0) - 0.7F) < 1.0E-4F, "70% with none");
        check(helper, Math.abs(AthanorBlockEntity.efficiency(-1) - 0.6F) < 1.0E-4F, "60% at -1");
        check(helper, AthanorBlockEntity.efficiency(3) == 1, "100% at +3");
        check(helper, AthanorBlockEntity.operationTicks(0, 1) == 400, "20 s with none");
        check(helper, AthanorBlockEntity.operationTicks(-1, 1) == 500, "25 s at -1");
        check(helper, AthanorBlockEntity.operationTicks(1, 1) == 300 &&
                AthanorBlockEntity.operationTicks(2, 1) == 200 && AthanorBlockEntity.operationTicks(3, 1) == 100,
                "a quarter less a level");
        check(helper, AthanorBlockEntity.operationTicks(0, 2) == 200, "fuel twice as fast halves it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itWaitsForRoomInItsPool(GameTestHelper helper) {
        AthanorBlockEntity athanor = ready(helper, new ItemStack(Items.IRON_INGOT));
        Aspect other = ArcanaAspects.WATER;
        check(helper, !ArcanaAPI.get().aspect().getAspectsForStack(new ItemStack(Items.IRON_INGOT)).contains(other),
                "iron shouldn't have water for this test");
        // A full alembic of water, so the water stays in the pool
        alembicAt(helper, 1).setContents(other, AlembicBlockEntity.CAPACITY);
        athanor.setPool(other, athanor.capacity());
        helper.runAtTickTime(5, () -> {
            check(helper, !athanor.canWork() && !lit(helper), "no room, no work");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void hoppersFeedFuelAndItemsAndTakeOnlyLeftovers(GameTestHelper helper) {
        AthanorBlockEntity athanor = ready(helper, ItemStack.EMPTY);
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.FUEL_SLOT, ItemStack.EMPTY);
        IItemHandler side = capability(athanor, ForgeCapabilities.ITEM_HANDLER);
        check(helper, insert(side, new ItemStack(Items.BARRIER)).getCount() == 1, "no aspects, no fuel: refused");
        check(helper, insert(side, new ItemStack(Items.IRON_INGOT)).isEmpty() &&
                athanor.getInventory().getStackInSlot(AthanorBlockEntity.INPUT_SLOT).is(Items.IRON_INGOT),
                "iron goes in to digest");
        check(helper, insert(side, new ItemStack(Items.LAVA_BUCKET)).isEmpty() &&
                athanor.getInventory().getStackInSlot(AthanorBlockEntity.FUEL_SLOT).is(Items.LAVA_BUCKET),
                "lava goes in to burn");
        check(helper, side.extractItem(0, 1, false).isEmpty() && side.extractItem(1, 1, false).isEmpty(),
                "neither can be taken out");
        helper.runAtTickTime(3, () -> {
            check(helper, athanor.isBurning(), "the lava burns");
            check(helper, side.extractItem(0, 1, false).is(Items.BUCKET), "its bucket is left to take");
            helper.succeed();
        });
    }

    /** Inserts like a hopper: into each slot in turn. */
    private static ItemStack insert(IItemHandler handler, ItemStack stack) {
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            stack = handler.insertItem(slot, stack, false);
        }
        return stack;
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void pipesFillItWithWaterOnly(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 1);
        IFluidHandler tank = capability(athanor, ForgeCapabilities.FLUID_HANDLER);
        check(helper, tank.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "no lava");
        check(helper, tank.fill(new FluidStack(Fluids.WATER, 5000), IFluidHandler.FluidAction.EXECUTE) ==
                AthanorBlockEntity.WATER_CAPACITY, "water up to 4000 mB");
        check(helper, tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "none drained");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenItDropsItsItems(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 0);
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 3));
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 2));
        helper.setBlock(ATHANOR, Blocks.AIR);
        AABB around = new AABB(helper.absolutePos(ATHANOR)).inflate(2);
        int coal = 0;
        int iron = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
            coal += item.getItem().is(Items.COAL) ? item.getItem().getCount() : 0;
            iron += item.getItem().is(Items.IRON_INGOT) ? item.getItem().getCount() : 0;
        }
        check(helper, coal == 3 && iron == 2, "drops its coal and iron");
        helper.killAllEntities();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenItLetsItsPoolOutAsGoo(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 0);
        athanor.setPool(ArcanaAspects.WATER, 20);
        helper.setBlock(ATHANOR, Blocks.AIR);
        check(helper, gooAbove(helper, ATHANOR), "goo where it stood");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itsScreenSeesItsPoolAndVentingToggles(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 0);
        athanor.setPool(ArcanaAspects.FIRE, 7);
        Player player = helper.makeMockSurvivalPlayer();
        AthanorMenu menu = new AthanorMenu(0, player.getInventory(), athanor);
        check(helper, menu.pool().equals(Map.of(ArcanaAspects.FIRE, 7)), "sees the fire");
        check(helper, menu.capacity() == 64, "holds 64");
        check(helper, menu.clickMenuButton(player, AthanorMenu.TOGGLE_VENTING_BUTTON) && athanor.isVenting(),
                "venting turned on");
        check(helper, !menu.clickMenuButton(player, 1), "no such button");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void ventingLetsOutWhatNoAlembicCouldTake(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 2);
        alembicAt(helper, 1).setFilter(ArcanaAspects.WATER);
        alembicAt(helper, 2).setContents(ArcanaAspects.EARTH, AlembicBlockEntity.CAPACITY);
        athanor.setPool(ArcanaAspects.FIRE, 8);
        athanor.setPool(ArcanaAspects.EARTH, 8);
        athanor.setVenting(true);
        helper.runAtTickTime(15, () -> {
            check(helper, athanor.poolAmount(ArcanaAspects.FIRE) == 0, "fire has no alembic: vented");
            check(helper, athanor.poolAmount(ArcanaAspects.EARTH) == 8,
                    "earth waits for its full alembic, not vented");
            check(helper, gooAbove(helper, ATHANOR.above(3)), "goo above the top alembic");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void withoutVentingItWaits(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 1);
        alembicAt(helper, 1).setFilter(ArcanaAspects.WATER);
        athanor.setPool(ArcanaAspects.FIRE, 8);
        helper.runAtTickTime(15, () -> {
            check(helper, athanor.poolAmount(ArcanaAspects.FIRE) == 8, "fire waits");
            check(helper, !gooAbove(helper, ATHANOR.above(2)), "no goo");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void ventingItWorksWithAFullPool(GameTestHelper helper) {
        AthanorBlockEntity athanor = ready(helper, new ItemStack(Items.IRON_INGOT));
        alembicAt(helper, 1).setContents(ArcanaAspects.WATER, AlembicBlockEntity.CAPACITY);
        athanor.setPool(ArcanaAspects.WATER, athanor.capacity());
        check(helper, !athanor.canWork(), "a full pool stops it");
        athanor.setVenting(true);
        check(helper, athanor.canWork(), "venting, it works anyway");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEmptyJarMakesThePoolBigger(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 0);
        IItemHandler slots = athanor.getInventory();
        check(helper, athanor.capacity() == 64 && !athanor.voids(), "64 without a jar");
        ItemStack full = new ItemStack(ArcanaBlocks.JAR.get());
        CompoundTag held = new CompoundTag();
        held.putString(JarBlockEntity.TAG_ASPECT, "arcana:fire");
        held.putInt(JarBlockEntity.TAG_AMOUNT, 10);
        BlockItem.setBlockEntityData(full, ArcanaBlockEntities.JAR.get(), held);
        check(helper, slots.insertItem(AthanorBlockEntity.JAR_SLOT, full, true).getCount() == 1,
                "a jar with essentia in it is refused");
        check(helper, slots.insertItem(AthanorBlockEntity.JAR_SLOT, new ItemStack(ArcanaBlocks.CREATIVE_JAR.get()),
                true).getCount() == 1, "so is the creative jar");
        check(helper, slots.insertItem(AthanorBlockEntity.JAR_SLOT, new ItemStack(ArcanaBlocks.PRESSURE_JAR.get(), 2),
                false).getCount() == 1, "takes one jar of any other kind");
        check(helper, athanor.capacity() == 128 && !athanor.voids(), "128 with it, and nothing voided");
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.JAR_SLOT, new ItemStack(ArcanaBlocks.VOID_JAR.get()));
        check(helper, athanor.capacity() == 128 && athanor.voids(), "a void jar: 128, and voids the rest");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itRefusesItemsTooBigForItsPoolUnlessItVoids(GameTestHelper helper) {
        ItemStack none = ItemStack.EMPTY;
        ItemStack jar = new ItemStack(ArcanaBlocks.JAR.get());
        ItemStack big = null;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (AthanorBlockEntity.hasAspects(stack) && !AthanorBlockEntity.canHold(stack, none, none)) {
                big = stack;
                break;
            }
        }
        if (big == null) {
            throw new GameTestAssertException("needs an item that gives more than 64 essentia");
        }
        AthanorBlockEntity athanor = place(helper, 0);
        check(helper, athanor.getInventory().insertItem(AthanorBlockEntity.INPUT_SLOT, big, true).getCount() == 1,
                "too big for 64: refused");
        athanor.getInventory().setStackInSlot(AthanorBlockEntity.JAR_SLOT, new ItemStack(ArcanaBlocks.VOID_JAR.get()));
        check(helper, athanor.getInventory().insertItem(AthanorBlockEntity.INPUT_SLOT, big, true).isEmpty(),
                "a void jar takes anything");
        check(helper, AthanorBlockEntity.canHold(new ItemStack(Items.IRON_INGOT), none, jar), "iron fits");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void voidingKeepsTheSameShareOfEachAspect(GameTestHelper helper) {
        Map<Aspect, Integer> essentia = new LinkedHashMap<>();
        essentia.put(ArcanaAspects.FIRE, 150);
        essentia.put(ArcanaAspects.WATER, 75);
        essentia.put(ArcanaAspects.EARTH, 31);
        Map<Aspect, Integer> kept = AthanorBlockEntity.trimmed(essentia, 128);
        int total = kept.values().stream().mapToInt(Integer::intValue).sum();
        check(helper, total == 128, "128 kept, not " + total);
        // Exactly 75, 37.5 and 15.5: each keeps half, give or take the unit rounding hands out
        check(helper, kept.get(ArcanaAspects.FIRE) == 75 &&
                kept.get(ArcanaAspects.WATER) + kept.get(ArcanaAspects.EARTH) == 53 &&
                Math.abs(kept.get(ArcanaAspects.WATER) - 37.5) < 1 &&
                Math.abs(kept.get(ArcanaAspects.EARTH) - 15.5) < 1,
                "half of each, rounded");
        check(helper, AthanorBlockEntity.trimmed(Map.of(ArcanaAspects.FIRE, 5), 128).get(ArcanaAspects.FIRE) == 5,
                "under the limit, untouched");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void itPushesTheOldestAspectFirst(GameTestHelper helper) {
        AthanorBlockEntity athanor = place(helper, 2);
        athanor.setPool(ArcanaAspects.WATER, 4);
        athanor.setPool(ArcanaAspects.FIRE, 4);
        helper.runAtTickTime(3, () -> {
            check(helper, athanor.getPushing() == ArcanaAspects.WATER, "water came first");
            check(helper, alembicAt(helper, 1).getAspect() == ArcanaAspects.WATER &&
                    alembicAt(helper, 2).isEmpty(), "only water moved so far");
        });
        helper.succeedWhen(() -> check(helper, athanor.getPool().isEmpty() &&
                alembicAt(helper, 2).getAspect() == ArcanaAspects.FIRE, "then the fire"));
    }

    /** Whether there's goo at or anywhere up to 8 blocks above a position: gas goo rises. */
    private static boolean gooAbove(GameTestHelper helper, BlockPos from) {
        for (int up = 0; up <= 8; up++) {
            if (helper.getBlockState(from.above(up)).getBlock() instanceof TaintedGooBlock) {
                return true;
            }
        }
        return false;
    }

    private static AlembicBlockEntity alembicAt(GameTestHelper helper, int level) {
        if (!(helper.getBlockEntity(ATHANOR.above(level)) instanceof AlembicBlockEntity alembic)) {
            throw new GameTestAssertException("no alembic " + level);
        }
        return alembic;
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}
