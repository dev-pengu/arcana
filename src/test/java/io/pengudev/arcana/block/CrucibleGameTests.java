package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The crucible block. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CrucibleGameTests {

    private static final BlockPos CRUCIBLE = new BlockPos(1, 2, 1);

    /** Whether the shape covers the point, given in pixels. */
    private static boolean solidAt(VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(x / 16, y / 16, z / 16));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itIsAHollowPotOnLegs(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockState state = helper.getBlockState(CRUCIBLE);
        VoxelShape shape = state.getCollisionShape(helper.getLevel(), helper.absolutePos(CRUCIBLE),
                CollisionContext.empty());
        check(helper, !solidAt(shape, 8, 10, 8), "open inside");
        check(helper, solidAt(shape, 8, 3, 8), "a floor");
        check(helper, solidAt(shape, 1, 10, 8), "a wall");
        check(helper, !solidAt(shape, 8, 15.5, 8) && !solidAt(shape, 1, 15.5, 1), "15 pixels tall");
        check(helper, solidAt(shape, 1, 1, 1), "a leg at a corner");
        check(helper, !solidAt(shape, 8, 1, 1), "no leg between the corners");
        check(helper, !state.canOcclude(), "doesn't hide its neighbours' faces");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itDropsItselfWhenMinedWithAPickaxe(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockState state = helper.getBlockState(CRUCIBLE);
        BlockPos pos = helper.absolutePos(CRUCIBLE);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        check(helper, drops.size() == 1 && drops.get(0).is(ArcanaBlocks.CRUCIBLE.asItem()), "drops itself");
        check(helper, state.requiresCorrectToolForDrops(), "needs a pickaxe, as a cauldron does");
        check(helper, state.is(BlockTags.MINEABLE_WITH_PICKAXE), "mined with a pickaxe");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itKeepsItsContentsInABlockEntity(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        check(helper, helper.getBlockEntity(CRUCIBLE) instanceof CrucibleBlockEntity, "has a crucible block entity");
        CrucibleBlockEntity crucible = (CrucibleBlockEntity) helper.getBlockEntity(CRUCIBLE);
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE), helper.getBlockState(CRUCIBLE),
                crucible.saveWithFullMetadata());
        check(helper, loaded instanceof CrucibleBlockEntity, "loads back as a crucible");
        check(helper, crucible.getUpdatePacket() != null, "sends its contents to clients");
        check(helper, helper.getBlockState(CRUCIBLE).getRenderShape() == RenderShape.MODEL, "drawn from its model");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void bucketsFillAndEmptyIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, !full(helper) && player.getMainHandItem().is(Items.BUCKET), "nothing to take from it empty");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, full(helper), "a water bucket fills it");
        check(helper, player.getMainHandItem().is(Items.BUCKET), "leaves an empty bucket");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "won't take a second bucket");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, water(helper) == 0, "an empty bucket takes the water");
        check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "and comes back full");

        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, water(helper) == 2 && player.getMainHandItem().is(Items.BUCKET),
                "an empty bucket takes nothing from half a crucible");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, full(helper) && player.getMainHandItem().is(Items.BUCKET), "a water bucket tops it up");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fireSoulFireAndLavaSourcesHeatIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockPos crucible = helper.absolutePos(CRUCIBLE);
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "nothing under it: not heated");
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "fire heats it");
        helper.setBlock(CRUCIBLE.below(2), Blocks.SOUL_SOIL);
        helper.setBlock(CRUCIBLE.below(), Blocks.SOUL_FIRE);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "soul fire heats it");
        helper.setBlock(CRUCIBLE.below(), Blocks.LAVA);
        check(helper, CrucibleBlock.isHeated(helper.getLevel(), crucible), "a lava source heats it");
        helper.setBlock(CRUCIBLE.below(), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "flowing lava doesn't");
        helper.setBlock(CRUCIBLE.below(), Blocks.MAGMA_BLOCK);
        check(helper, !CrucibleBlock.isHeated(helper.getLevel(), crucible), "a magma block doesn't");
        helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void waterOverFireBoilsAfterTheBoilTime(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        long start = helper.getTick();
        helper.runAfterDelay(boilTicks - 5, () -> check(helper, !crucible(helper).isBoiling(),
                "not boiling before the boil time"));
        helper.succeedWhen(() -> {
            helper.assertTrue(crucible(helper).isBoiling(), "boiling");
            check(helper, helper.getTick() - start >= boilTicks - 1, "boiled too soon");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void itNeedsWaterToBoil(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        helper.runAfterDelay(boilTicks + 10, () -> {
            check(helper, !crucible(helper).isBoiling() && crucible(helper).getHeatLevel() == 0,
                    "an empty pot stays cold");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void offTheHeatItStopsBoilingAndCools(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        helper.runAfterDelay(boilTicks + 5, () -> {
            check(helper, crucible(helper).isBoiling(), "boiling over the fire");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
        });
        helper.runAfterDelay(boilTicks + 10, () -> {
            check(helper, !crucible(helper).isBoiling(), "stops boiling off the heat");
            int heat = crucible(helper).getHeatLevel();
            check(helper, heat < boilTicks && heat > 0, "cools gradually, " + heat);
            helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        });
        helper.runAfterDelay(boilTicks + 30, () -> {
            check(helper, crucible(helper).isBoiling(), "back on the fire, it soon boils again");
            Player player = helper.makeMockSurvivalPlayer();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(CRUCIBLE, player);
        });
        helper.runAfterDelay(boilTicks + 32, () -> {
            check(helper, !crucible(helper).isBoiling() && crucible(helper).getHeatLevel() == 0,
                    "emptying it loses the heat");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void itRemembersItsHeat(GameTestHelper helper) {
        int boilTicks = CrucibleBlockEntity.boilTicks();
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        helper.runAfterDelay(boilTicks + 5, () -> {
            CrucibleBlockEntity crucible = crucible(helper);
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE),
                    helper.getBlockState(CRUCIBLE), crucible.saveWithFullMetadata());
            check(helper, loaded instanceof CrucibleBlockEntity copy && copy.isBoiling() &&
                    copy.getHeatLevel() == crucible.getHeatLevel(), "saves its heat and that it's boiling");
            check(helper, crucible.getUpdateTag().getBoolean("boiling"), "tells clients it's boiling");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void addonsCanFillItThroughTheApi(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        helper.setBlock(CRUCIBLE.east(), Blocks.CAULDRON);
        check(helper, ArcanaAPI.get().alchemy().getCrucible(helper.getLevel(), helper.absolutePos(CRUCIBLE.east())) ==
                null, "no crucible where there isn't one");
        Crucible crucible = ArcanaAPI.get().alchemy().getCrucible(helper.getLevel(), helper.absolutePos(CRUCIBLE));
        check(helper, crucible != null && !crucible.hasWater(), "finds the empty crucible");
        check(helper, crucible.fill(true) && !full(helper), "simulating a fill says it would, changing nothing");
        check(helper, crucible.fill(false) && full(helper) && crucible.hasWater(), "fills it");
        checkEquals(helper, Crucible.WATER_CAPACITY, crucible.getWater(), "full, a bucket of it");
        check(helper, !crucible.fill(true) && !crucible.fill(false), "won't fill it twice");
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, 1));
        check(helper, crucible.fill(false) && full(helper), "tops up a crucible a quarter full");
        check(helper, crucible.getBoilTicks() == CrucibleBlockEntity.boilTicks() && crucible.getHeatLevel() == 0 &&
                !crucible.isBoiling(), "cold, with the configured boil time");
        helper.succeed();
    }

    /** A crucible of water over fire, on netherrack. */
    private static void boilingCrucible(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
    }

    /** Drops the stack into the crucible, resting in the water. */
    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        BlockPos pos = helper.absolutePos(CRUCIBLE);
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static AspectList aspectsOf(GameTestHelper helper, ItemStack stack) {
        AspectList aspects = ArcanaAPI.get().aspect().getAspectsForStack(stack);
        check(helper, !aspects.isEmpty(), stack.getItem() + " should have aspects for this test");
        return aspects;
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void boilingWaterDissolvesItemsWithAspects(GameTestHelper helper) {
        AspectList each = aspectsOf(helper, new ItemStack(Items.IRON_INGOT));
        check(helper, ArcanaAPI.get().aspect().getAspectsForStack(new ItemStack(Items.BARRIER)).isEmpty(),
                "a barrier should have no aspects for this test");
        boilingCrucible(helper);
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 2, () -> {
            check(helper, crucible(helper).isBoiling(), "boiling");
            ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT, 3));
            ItemEntity barrier = drop(helper, new ItemStack(Items.BARRIER));
            helper.runAfterDelay(5, () -> {
                check(helper, !iron.isAlive(), "the iron dissolved");
                checkEquals(helper, each.multiply(3), crucible(helper).getAspects(), "the whole stack's aspects");
                check(helper, barrier.isAlive(), "a barrier, with no aspects, stays");
                helper.getLevel().getEntitiesOfClass(ItemEntity.class, barrier.getBoundingBox().inflate(2))
                        .forEach(ItemEntity::discard);
                ItemEntity more = drop(helper, new ItemStack(Items.IRON_INGOT));
                helper.runAfterDelay(5, () -> {
                    check(helper, !more.isAlive(), "more iron dissolved");
                    checkEquals(helper, each.multiply(4), crucible(helper).getAspects(), "aspects add up");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void waterThatIsntBoilingDissolvesNothing(GameTestHelper helper) {
        aspectsOf(helper, new ItemStack(Items.IRON_INGOT));
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT));
        helper.runAfterDelay(10, () -> {
            check(helper, iron.isAlive() && crucible(helper).getAspects().isEmpty(), "cold water dissolves nothing");
            iron.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400, batch = "crucible_itKeepsItsAspectsUntilEmptied")
    public static void itKeepsItsAspectsUntilEmptied(GameTestHelper helper) {
        AspectList each = aspectsOf(helper, new ItemStack(Items.IRON_INGOT));
        boilingCrucible(helper);
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 2, () -> drop(helper, new ItemStack(Items.IRON_INGOT)));
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 8, () -> {
            CrucibleBlockEntity crucible = crucible(helper);
            checkEquals(helper, each, crucible.getAspects(), "dissolved");
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE), helper.getBlockState(CRUCIBLE),
                    crucible.saveWithFullMetadata());
            check(helper, loaded instanceof CrucibleBlockEntity copy && each.equals(copy.getAspects()),
                    "saves its aspects");
            check(helper, crucible.getUpdateTag().contains("aspects"), "sends its aspects to clients");
            Player player = helper.makeMockSurvivalPlayer();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(CRUCIBLE, player);
        });
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 10, () -> {
            check(helper, crucible(helper).getAspects().isEmpty(), "emptying the water takes its aspects");
            check(helper, gooAbove(helper, GooForm.GAS) + gooAbove(helper, GooForm.LIQUID) > 0,
                    "and wastes them as goo");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
            clearGoo(helper);
            helper.succeed();
        });
    }

    /** A player who knows the test gold recipe: iron, 5 order and 2 crystal make two gold. */
    private static ServerPlayer alchemist(GameTestHelper helper, boolean knows) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.moveTo(helper.absoluteVec(new Vec3(3.5, 2, 1.5)));
        if (knows) {
            Knowledge knowledge = Objects.requireNonNull(
                    ArcanaAPI.get().knowledge().get(new ResourceLocation("arcana_test", "arcane_recipe")));
            ArcanaAPI.get().knowledge().forceUnlock(player, knowledge);
        }
        return player;
    }

    private static List<ItemEntity> thrownOut(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(CRUCIBLE)).inflate(3),
                item -> item.isAlive() && item.getPersistentData().getBoolean(CrucibleBlockEntity.RESULT_TAG));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aKnownCatalystMakesAsManyAsTheAspectsAllow(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        CrucibleBlockEntity crucible = crucible(helper);
        crucible.addAspects(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 12),
                new AspectStack(ArcanaAspects.CRYSTAL, 10), new AspectStack(ArcanaAspects.FIRE, 3)));
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT, 3));
        check(helper, crucible.craftFrom(iron, alchemist(helper, true)), "made something");

        check(helper, iron.isAlive() && iron.getItem().getCount() == 1, "two irons used, one left over");
        checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.ORDER, 2),
                new AspectStack(ArcanaAspects.CRYSTAL, 6), new AspectStack(ArcanaAspects.FIRE, 3)),
                crucible.getAspects(), "aspects used twice, others untouched");
        List<ItemEntity> results = thrownOut(helper);
        int gold = results.stream().filter(item -> item.getItem().is(Items.GOLD_INGOT))
                .mapToInt(item -> item.getItem().getCount()).sum();
        checkEquals(helper, 4, gold, "two crafts of two gold");
        checkEquals(helper, CrucibleBlock.SEGMENTS - 1, water(helper), "one throw boils away a quarter of the water");
        BlockPos pos = helper.absolutePos(CRUCIBLE);
        check(helper, results.stream().allMatch(item -> item.getY() > pos.getY() + 1 &&
                item.getDeltaMovement().y > 0), "thrown up out of the crucible");
        check(helper, results.stream().allMatch(item -> item.getDeltaMovement().x > 0),
                "towards the player, to the east");
        results.forEach(ItemEntity::discard);
        iron.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCatalystMakesNothingForSomeoneWhoDoesntKnowIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        CrucibleBlockEntity crucible = crucible(helper);
        AspectList plenty = AspectList.of(new AspectStack(ArcanaAspects.ORDER, 50),
                new AspectStack(ArcanaAspects.CRYSTAL, 50));
        crucible.addAspects(plenty);
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT, 2));
        check(helper, !crucible.craftFrom(iron, alchemist(helper, false)), "made nothing");
        check(helper, iron.isAlive() && iron.getItem().getCount() == 2, "kept the iron");
        checkEquals(helper, plenty, crucible.getAspects(), "kept the aspects");
        check(helper, thrownOut(helper).isEmpty(), "threw nothing out");
        iron.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCatalystMakesNothingWithoutEnoughAspects(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        CrucibleBlockEntity crucible = crucible(helper);
        crucible.addAspects(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 4),
                new AspectStack(ArcanaAspects.CRYSTAL, 50)));
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT));
        check(helper, !crucible.craftFrom(iron, alchemist(helper, true)), "made nothing short of order");
        check(helper, iron.isAlive() && thrownOut(helper).isEmpty(), "nothing used, nothing thrown out");
        iron.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void resultsThatLandBackInDontDissolve(GameTestHelper helper) {
        aspectsOf(helper, new ItemStack(Items.GOLD_INGOT));
        boilingCrucible(helper);
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 2, () -> {
            ItemEntity gold = drop(helper, new ItemStack(Items.GOLD_INGOT));
            gold.getPersistentData().putBoolean(CrucibleBlockEntity.RESULT_TAG, true);
            helper.runAfterDelay(5, () -> {
                check(helper, gold.isAlive() && crucible(helper).getAspects().isEmpty(), "the result stays whole");
                gold.discard();
                helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "crucible_sneakClickingWithAnEmptyHandEmptiesIt")
    public static void sneakClickingWithAnEmptyHandEmptiesIt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        crucible(helper).addAspects(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 4)));
        Player player = helper.makeMockSurvivalPlayer();

        helper.useBlock(CRUCIBLE, player);
        check(helper, !crucible(helper).getAspects().isEmpty(), "a plain click keeps the aspects");

        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(CRUCIBLE, player);
        check(helper, !crucible(helper).getAspects().isEmpty(), "sneak clicking holding something keeps them");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CRUCIBLE, player);
        check(helper, crucible(helper).getAspects().isEmpty(), "sneak clicking empty-handed clears them");
        checkEquals(helper, 1, gooAbove(helper, GooForm.GAS), "wasting the 4 order as a unit of gas");
        check(helper, !full(helper), "and pours out the water");

        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        helper.useBlock(CRUCIBLE, player);
        check(helper, !full(helper), "plain water is poured out too");
        clearGoo(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void rainFillsItButSnowDoesnt(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        BlockPos pos = helper.absolutePos(CRUCIBLE);
        for (Biome.Precipitation weather : List.of(Biome.Precipitation.SNOW, Biome.Precipitation.NONE)) {
            for (int i = 0; i < 1000; i++) {
                helper.getBlockState(CRUCIBLE).getBlock().handlePrecipitation(helper.getBlockState(CRUCIBLE),
                        helper.getLevel(), pos, weather);
            }
            check(helper, !full(helper), weather + " doesn't fill it");
        }
        // At the default 5% chance, 1000 showers all missing is far too unlikely to happen
        for (int i = 0; i < 1000 && water(helper) == 0; i++) {
            helper.getBlockState(CRUCIBLE).getBlock().handlePrecipitation(helper.getBlockState(CRUCIBLE),
                    helper.getLevel(), pos, Biome.Precipitation.RAIN);
        }
        checkEquals(helper, 1, water(helper), "rain adds a quarter at a time");
        for (int i = 0; i < 3000 && !full(helper); i++) {
            helper.getBlockState(CRUCIBLE).getBlock().handlePrecipitation(helper.getBlockState(CRUCIBLE),
                    helper.getLevel(), pos, Biome.Precipitation.RAIN);
        }
        check(helper, full(helper), "rain fills it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void standingOnAHeatedCrucibleBurns(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE.below(2), Blocks.NETHERRACK);
        helper.setBlock(CRUCIBLE.below(), Blocks.FIRE);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CRUCIBLE.above());
        helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig was burned"));
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void standingOnAColdCrucibleIsSafe(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CRUCIBLE.above());
        helper.runAfterDelay(30, () -> {
            check(helper, pig.getHealth() == pig.getMaxHealth(), "the pig wasn't hurt");
            helper.succeed();
        });
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " +
                actual);
    }

    /** Adds up the goo of a form in the column above the crucible. */
    private static int gooAbove(GameTestHelper helper, GooForm form) {
        int units = 0;
        for (int y = 1; y <= 8; y++) {
            BlockState state = helper.getBlockState(CRUCIBLE.above(y));
            if (state.is(TaintedGoo.block(form))) {
                units += state.getValue(TaintedGooBlock.UNITS);
            }
        }
        return units;
    }

    /** Removes goo the crucible released, before it drifts into the tests around. */
    private static void clearGoo(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CRUCIBLE.offset(-4, -2, -4), CRUCIBLE.offset(4, 10, 4))) {
            if (helper.getBlockState(pos).getBlock() instanceof TaintedGooBlock) {
                helper.setBlock(pos, Blocks.AIR);
            }
        }
    }

    /** Makes aspects decay soon and often, for a test in its own batch; give back the config afterward. */
    private static void fastDecay(int interval) {
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        config.decayDelayTicks = 2;
        config.decayIntervalTicks = interval;
    }

    private static void defaultDecay() {
        AlchemyConfig defaults = new AlchemyConfig();
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        config.decayDelayTicks = defaults.decayDelayTicks;
        config.decayIntervalTicks = defaults.decayIntervalTicks;
    }

    // Wasting aspects

    @GameTest(template = "empty", timeoutTicks = 20, batch = "crucible_breakingItWastesItsAspects")
    public static void breakingItWastesItsAspectsWhereItStood(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE,
                ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, CrucibleBlock.SEGMENTS));
        crucible(helper).addAspects(AspectList.of(new AspectStack(ArcanaAspects.FIRE, 100),
                new AspectStack(ArcanaAspects.EARTH, 25)));
        helper.destroyBlock(CRUCIBLE);
        BlockState there = helper.getBlockState(CRUCIBLE);
        check(helper, there.is(TaintedGoo.block(GooForm.GAS)) && there.getValue(TaintedGooBlock.UNITS) == 16,
                "100 fire makes a full block of gas where it stood, got " + there);
        BlockState above = helper.getBlockState(CRUCIBLE.above());
        check(helper, above.is(TaintedGoo.block(GooForm.LIQUID)) && above.getValue(TaintedGooBlock.UNITS) == 4,
                "25 earth makes a quarter block of liquid, above the gas, got " + above);
        clearGoo(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "crucible_aspectsOverItsCapacityAreWasted")
    public static void aspectsOverItsCapacityAreWasted(GameTestHelper helper) {
        checkEquals(helper, 128, crucible(helper, true).getCapacity(), "the default capacity");
        crucible(helper).addAspects(AspectList.of(new AspectStack(ArcanaAspects.FIRE, 100),
                new AspectStack(ArcanaAspects.WATER, 50)));
        checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 100),
                new AspectStack(ArcanaAspects.WATER, 28)), crucible(helper).getAspects(), "kept up to 128");
        checkEquals(helper, 4, gooAbove(helper, GooForm.LIQUID), "the other 22 water, as liquid goo");
        checkEquals(helper, 0, gooAbove(helper, GooForm.GAS), "no gas");
        checkEquals(helper, 0, water(helper), "overflowing boils away all the water");
        crucible(helper).addAspects(AspectList.EMPTY);
        checkEquals(helper, 0, water(helper), "and adding nothing changes nothing");
        clearGoo(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300, batch = "crucible_leftAspectsDecay_split")
    public static void leftCombinationsDecayIntoTheirParts(GameTestHelper helper) {
        fastDecay(20);
        boilingCrucible(helper);
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 2, () -> crucible(helper).addAspects(
                AspectList.of(new AspectStack(ArcanaAspects.ICE, 1))));
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 3, () -> checkEquals(helper,
                AspectList.of(new AspectStack(ArcanaAspects.ICE, 1)), crucible(helper).getAspects(), "not yet"));
        helper.succeedWhen(() -> {
            checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.FIRE, 1),
                    new AspectStack(ArcanaAspects.CHAOS, 1)), crucible(helper).getAspects(), "ice split");
            defaultDecay();
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300, batch = "crucible_leftAspectsDecay_evaporate")
    public static void leftPrimalsEvaporateIntoGoo(GameTestHelper helper) {
        fastDecay(1);
        boilingCrucible(helper);
        helper.runAfterDelay(CrucibleBlockEntity.boilTicks() + 2, () -> crucible(helper).addAspects(
                AspectList.of(new AspectStack(ArcanaAspects.FIRE, 7))));
        helper.succeedWhen(() -> {
            check(helper, crucible(helper).getAspects().isEmpty(), "all the fire evaporated");
            checkEquals(helper, 1, gooAbove(helper, GooForm.GAS), "6.25 points made a unit of gas, 0.75 waiting");
            defaultDecay();
            crucible(helper).empty();
            checkEquals(helper, 2, gooAbove(helper, GooForm.GAS), "emptying releases what was waiting, rounded up");
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
            clearGoo(helper);
        });
    }

    // Boiling dry

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void craftingWithTheLastQuarterBoilsItDry(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, 1));
        CrucibleBlockEntity crucible = crucible(helper);
        AspectList plenty = AspectList.of(new AspectStack(ArcanaAspects.ORDER, 50),
                new AspectStack(ArcanaAspects.CRYSTAL, 50));
        crucible.addAspects(plenty);
        ItemEntity iron = drop(helper, new ItemStack(Items.IRON_INGOT));
        check(helper, crucible.craftFrom(iron, alchemist(helper, true)), "made something");
        checkEquals(helper, 0, water(helper), "boiled dry");
        check(helper, !crucible.isBoiling() && crucible.getHeatLevel() == 0, "no longer boiling");
        checkEquals(helper, plenty.subtract(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 5),
                new AspectStack(ArcanaAspects.CRYSTAL, 2))), crucible.getAspects(), "keeps what's left");
        thrownOut(helper).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600, batch = "crucible_dryItWaits")
    public static void dryItWaitsUntilRefilledAndBoiling(GameTestHelper helper) {
        aspectsOf(helper, new ItemStack(Items.IRON_INGOT));
        boilingCrucible(helper);
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER, 1));
        int boil = CrucibleBlockEntity.boilTicks();
        helper.runAfterDelay(boil + 2, () -> {
            fastDecay(1);
            crucible(helper).addAspects(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 20),
                    new AspectStack(ArcanaAspects.CRYSTAL, 20)));
            ItemEntity catalyst = drop(helper, new ItemStack(Items.IRON_INGOT));
            check(helper, crucible(helper).craftFrom(catalyst, alchemist(helper, true)), "crafted");
            check(helper, water(helper) == 0 && !crucible(helper).isBoiling(), "crafting boiled it dry");
            thrownOut(helper).forEach(ItemEntity::discard);
            drop(helper, new ItemStack(Items.IRON_INGOT));
        });
        AspectList[] held = new AspectList[1];
        helper.runAfterDelay(boil + 3, () -> held[0] = crucible(helper).getAspects());
        helper.runAfterDelay(boil + 30, () -> {
            checkEquals(helper, held[0], crucible(helper).getAspects(), "no decay and nothing dissolved while dry");
            check(helper, !itemsInside(helper).isEmpty(), "the iron floats, undissolved");
            check(helper, crucible(helper).fill(false), "refilled");
        });
        helper.runAfterDelay(boil + 31, () -> {
            check(helper, !crucible(helper).isBoiling(), "the fresh water must boil again first");
            checkEquals(helper, held[0], crucible(helper).getAspects(), "still waiting while it heats");
        });
        helper.runAfterDelay(boil * 2 + 40, () -> {
            check(helper, crucible(helper).isBoiling(), "boiling again");
            check(helper, itemsInside(helper).isEmpty(), "the iron dissolved");
            // Decay splits combinations or evaporates primals, so either way the list differs.
            check(helper, !crucible(helper).getAspects().equals(
                    held[0].add(aspectsOf(helper, new ItemStack(Items.IRON_INGOT)))), "decay picked up again");
            defaultDecay();
            crucible(helper).empty();
            helper.setBlock(CRUCIBLE.below(), Blocks.AIR);
            clearGoo(helper);
            helper.succeed();
        });
    }

    // Pipes

    private static IFluidHandler pipeSide(GameTestHelper helper) {
        return crucible(helper).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                .orElseThrow(() -> new IllegalStateException("no fluid handler"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void pipesPourInWaterAnyAmountAtATime(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        IFluidHandler pipe = pipeSide(helper);
        checkEquals(helper, Crucible.WATER_CAPACITY, pipe.getTankCapacity(0), "holds a bucket");
        checkEquals(helper, 100, pipe.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.SIMULATE),
                "would take 100 mB");
        checkEquals(helper, 0, crucible(helper).getWater(), "simulating changes nothing");

        checkEquals(helper, 100, pipe.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE),
                "takes 100 mB");
        checkEquals(helper, 100, crucible(helper).getWater(), "holds 100 mB");
        checkEquals(helper, 1, water(helper), "drawn as a segment");
        check(helper, crucible(helper).hasWater(), "less than a segment is still water");
        checkEquals(helper, 100, pipe.getFluidInTank(0).getAmount(), "pipes see it");

        checkEquals(helper, 0, pipe.fill(new FluidStack(Fluids.LAVA, 500), IFluidHandler.FluidAction.EXECUTE),
                "no lava");
        check(helper, pipe.drain(500, IFluidHandler.FluidAction.EXECUTE).isEmpty() &&
                pipe.drain(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "pipes can't drain it");

        checkEquals(helper, 160, pipe.fill(new FluidStack(Fluids.WATER, 160), IFluidHandler.FluidAction.EXECUTE),
                "more water");
        checkEquals(helper, 2, water(helper), "260 mB draws two segments");
        checkEquals(helper, Crucible.WATER_CAPACITY - 260,
                pipe.fill(new FluidStack(Fluids.WATER, 5000), IFluidHandler.FluidAction.EXECUTE), "up to full");
        check(helper, full(helper) && crucible(helper).getWater() == Crucible.WATER_CAPACITY, "full");
        checkEquals(helper, 0, pipe.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE),
                "no more");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPartFilledCrucibleCraftsAndBucketsByMillibuckets(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE, ArcanaBlocks.CRUCIBLE.get());
        CrucibleBlockEntity crucible = crucible(helper);
        pipeSide(helper).fill(new FluidStack(Fluids.WATER, 400), IFluidHandler.FluidAction.EXECUTE);
        crucible.addAspects(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 50),
                new AspectStack(ArcanaAspects.CRYSTAL, 50)));
        ServerPlayer alchemist = alchemist(helper, true);
        check(helper, crucible.craftFrom(drop(helper, new ItemStack(Items.IRON_INGOT)), alchemist), "crafted");
        checkEquals(helper, 400 - Crucible.WATER_PER_CRAFT, crucible.getWater(), "a craft boils away 250 mB");
        checkEquals(helper, 1, water(helper), "150 mB draws a segment");
        check(helper, crucible.craftFrom(drop(helper, new ItemStack(Items.IRON_INGOT)), alchemist), "crafted again");
        checkEquals(helper, 0, crucible.getWater(), "boiled dry, not below");

        Player player = helper.makeMockSurvivalPlayer();
        pipeSide(helper).fill(new FluidStack(Fluids.WATER, 999), IFluidHandler.FluidAction.EXECUTE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, crucible.getWater() == 999 && player.getMainHandItem().is(Items.BUCKET),
                "an empty bucket takes nothing from 999 mB, though it's drawn full");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CRUCIBLE, player);
        check(helper, crucible.getWater() == Crucible.WATER_CAPACITY, "a water bucket tops it up");

        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CRUCIBLE), helper.getBlockState(CRUCIBLE),
                crucible.saveWithFullMetadata());
        check(helper, loaded instanceof CrucibleBlockEntity copy && copy.getWater() == Crucible.WATER_CAPACITY,
                "saves its water");
        thrownOut(helper).forEach(ItemEntity::discard);
        crucible.empty();
        clearGoo(helper);
        helper.succeed();
    }

    private static List<ItemEntity> itemsInside(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CRUCIBLE)),
                ItemEntity::isAlive);
    }

    private static CrucibleBlockEntity crucible(GameTestHelper helper, boolean place) {
        if (place) {
            helper.setBlock(CRUCIBLE,
                    ArcanaBlocks.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.WATER,
                            CrucibleBlock.SEGMENTS));
        }
        return crucible(helper);
    }

    private static boolean full(GameTestHelper helper) {
        return water(helper) == CrucibleBlock.SEGMENTS;
    }

    private static int water(GameTestHelper helper) {
        return helper.getBlockState(CRUCIBLE).getValue(CrucibleBlock.WATER);
    }

    private static CrucibleBlockEntity crucible(GameTestHelper helper) {
        return (CrucibleBlockEntity) helper.getBlockEntity(CRUCIBLE);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }
}
