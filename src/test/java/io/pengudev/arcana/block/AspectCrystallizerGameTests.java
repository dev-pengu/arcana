package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.block.AspectCrystallizerBlock;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;
import io.pengudev.arcana.datagen.research.ResearchIds;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.Objects;
import java.util.UUID;

/**
 * The aspect crystallizer: a tank of one aspect, filled by pipes, its essentia let out as goo when broken; and its
 * pedestal, holding a catalyst or the crystal it became, by hand or by hopper; and the catalyst turning into a crystal
 * of
 * the tank's aspect.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AspectCrystallizerGameTests {

    private static final BlockPos CRYSTALLIZER = new BlockPos(2, 2, 2);
    private static final int CAPACITY = AspectCrystallizerBlockEntity.CAPACITY;

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    private static AspectCrystallizerBlockEntity place(GameTestHelper helper) {
        helper.setBlock(CRYSTALLIZER, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        return at(helper, CRYSTALLIZER, AspectCrystallizerBlockEntity.class);
    }

    private static EssentiaHandler side(AspectCrystallizerBlockEntity crystallizer, Direction side) {
        return crystallizer.getCapability(EssentiaHandler.CAPABILITY, side)
                .orElseThrow(() -> new GameTestAssertException("no essentia on " + side));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itHoldsOneAspectUpToItsCapacity(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        EssentiaHandler north = side(crystallizer, Direction.NORTH);
        check(helper, north.insert(ArcanaAspects.FIRE, 10, true) == 10 && crystallizer.isEmpty(),
                "simulating changes nothing");
        check(helper, north.insert(ArcanaAspects.FIRE, 10, false) == 10, "takes fire");
        check(helper, north.insert(ArcanaAspects.WATER, 10, false) == 0, "not a second aspect");
        check(helper, side(crystallizer, Direction.DOWN).insert(ArcanaAspects.FIRE, 100, false) == CAPACITY - 10,
                "fills up to its capacity from below too");
        check(helper, crystallizer.getAmount() == CAPACITY, "full");
        check(helper, !crystallizer.getCapability(EssentiaHandler.CAPABILITY, Direction.UP).isPresent(),
                "nothing joins its top");
        check(helper, north.extract(ArcanaAspects.FIRE, 4, false) == 4 &&
                crystallizer.getAmount() == CAPACITY - 4, "it can be drawn from");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aPumpFillsItThroughAPipe(GameTestHelper helper) {
        BlockPos source = new BlockPos(1, 2, 2);
        helper.setBlock(source, ArcanaBlocks.JAR.get());
        at(helper, source, JarBlockEntity.class).setContents(ArcanaAspects.FIRE, 6);
        helper.setBlock(source.above(), ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, Direction.UP));
        BlockPos pipe = source.above(2);
        helper.setBlock(pipe, ArcanaBlocks.ESSENTIA_PIPE.get());
        BlockPos crystallizerPos = pipe.east();
        helper.setBlock(crystallizerPos, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        check(helper, EssentiaPipeBlock.isConnected(helper.getBlockState(pipe), Direction.EAST),
                "the pipe joins it");
        AspectCrystallizerBlockEntity crystallizer = at(helper, crystallizerPos, AspectCrystallizerBlockEntity.class);
        helper.succeedWhen(() -> check(helper, crystallizer.getAspect() == ArcanaAspects.FIRE &&
                crystallizer.getAmount() == 6, "all 6 fire pumped in, had " + crystallizer.getAmount()));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenItLetsItsEssentiaOutAsGoo(GameTestHelper helper) {
        place(helper).setContents(ArcanaAspects.FIRE, 10);
        helper.setBlock(CRYSTALLIZER, Blocks.AIR);
        check(helper, helper.getBlockState(CRYSTALLIZER).getBlock() instanceof TaintedGooBlock, "goo where it stood");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itsTowerTurnsWithIt(GameTestHelper helper) {
        AABB tower = new AABB(9 / 16.0, 0, 9 / 16.0, 12 / 16.0, 1, 12 / 16.0);
        check(helper, AspectCrystallizerBlock.turned(tower, Direction.NORTH).equals(tower), "north is as modelled");
        // A quarter turn clockwise from above: the back right corner goes to the front right
        AABB east = AspectCrystallizerBlock.turned(tower, Direction.EAST);
        check(helper, close(east, new AABB(4 / 16.0, 0, 9 / 16.0, 7 / 16.0, 1, 12 / 16.0)), "east: " + east);
        AABB south = AspectCrystallizerBlock.turned(tower, Direction.SOUTH);
        check(helper, close(south, new AABB(4 / 16.0, 0, 4 / 16.0, 7 / 16.0, 1, 7 / 16.0)), "south: " + south);
        helper.setBlock(CRYSTALLIZER, ArcanaBlocks.ASPECT_CRYSTALLIZER.get().defaultBlockState()
                .setValue(AspectCrystallizerBlock.FACING, Direction.EAST));
        check(helper, helper.getBlockState(CRYSTALLIZER).getShape(helper.getLevel(), helper.absolutePos(CRYSTALLIZER))
                .bounds().maxY == 1, "its shape reaches the top of the tower");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCatalystGoesOnThePedestalByHandAndComesBackOff(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        Player player = player(helper, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        helper.useBlock(CRYSTALLIZER, player);
        check(helper, crystallizer.getItem().isEmpty(), "not just any item");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.QUARTZ, 3));
        helper.useBlock(CRYSTALLIZER, player);
        check(helper, crystallizer.getItem().is(Items.QUARTZ) && crystallizer.getItem().getCount() == 1,
                "one nether quartz goes on");
        check(helper, player.getMainHandItem().getCount() == 2, "from the player's hand");
        helper.useBlock(CRYSTALLIZER, player);
        check(helper, player.getMainHandItem().getCount() == 2, "only one at a time");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CRYSTALLIZER, player);
        check(helper, crystallizer.getItem().isEmpty(), "an empty hand takes it back");
        check(helper, player.getInventory().countItem(Items.QUARTZ) == 1, "into the player's inventory");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPlayerWhoHasntLearnedCrystallizationCantUseIt(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        ServerPlayer player = (ServerPlayer) player(helper, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.QUARTZ, 3));
        click(helper, player);
        check(helper, crystallizer.getItem().isEmpty(), "no catalyst placed without the knowledge");
        check(helper, player.getMainHandItem().getCount() == 3, "still in hand");

        crystallizer.setItem(ArcanaItems.ASPECT_CRYSTAL.get().of(ArcanaAspects.AIR));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, player);
        check(helper, !crystallizer.getItem().isEmpty(), "nor anything taken off");

        ServerPlayer learned = (ServerPlayer) player(helper, true);
        click(helper, learned);
        check(helper, crystallizer.getItem().isEmpty(), "but a player who learned it can");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPlayerWhoHasntLearnedCrystallizationCanStillBuildAgainstIt(GameTestHelper helper) {
        place(helper);
        ServerPlayer player = (ServerPlayer) player(helper, false);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(CRYSTALLIZER)), Direction.UP,
                        helper.absolutePos(CRYSTALLIZER), false));
        helper.assertBlockPresent(Blocks.STONE, CRYSTALLIZER.above());
        helper.succeed();
    }

    /** Right-clicks the crystallizer as a player does, through Forge's interaction events. */
    private static void click(GameTestHelper helper, ServerPlayer player) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(CRYSTALLIZER)), Direction.NORTH,
                        helper.absolutePos(CRYSTALLIZER), false));
    }

    /**
     * A survival player that can hold knowledge: a fake server player, as {@code makeMockServerPlayerInLevel} crashes
     * under Forge 1.20.1.
     */
    private static Player player(GameTestHelper helper, boolean knowsCrystallization) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        if (knowsCrystallization) {
            Knowledge knowledge = Objects.requireNonNull(ArcanaAPI.get().knowledge()
                    .get(ResearchIds.Knowledge.ASPECT_CRYSTALLIZATION), "aspect crystallization isn't loaded");
            ArcanaAPI.get().knowledge().forceUnlock(player, knowledge);
        }
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void hoppersPutCatalystsInAndTakeOnlyCrystalsOut(GameTestHelper helper) {
        BlockPos below = CRYSTALLIZER.below();
        helper.setBlock(below, Blocks.HOPPER);
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        helper.setBlock(CRYSTALLIZER.above(), Blocks.HOPPER);
        HopperBlockEntity above = at(helper, CRYSTALLIZER.above(), HopperBlockEntity.class);
        above.setItem(0, new ItemStack(Items.DIRT));
        above.setItem(1, new ItemStack(Items.QUARTZ));
        helper.runAfterDelay(20, () -> {
            check(helper, crystallizer.getItem().is(Items.QUARTZ), "the hopper above puts the quartz in");
            check(helper, above.getItem(0).is(Items.DIRT), "but not the dirt");
            check(helper, at(helper, below, HopperBlockEntity.class).isEmpty(),
                    "the hopper below leaves the catalyst alone");
            crystallizer.setItem(ArcanaItems.ASPECT_CRYSTAL.get().of(ArcanaAspects.FIRE));
            helper.runAfterDelay(20, () -> {
                check(helper, crystallizer.getItem().isEmpty(), "the hopper below takes the crystal out");
                check(helper, CrystalItem.getAspect(at(helper, below, HopperBlockEntity.class).getItem(0)) ==
                        ArcanaAspects.FIRE, "the fire crystal");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void brokenItDropsThePedestalsItem(GameTestHelper helper) {
        place(helper).setItem(new ItemStack(Items.QUARTZ));
        helper.setBlock(CRYSTALLIZER, Blocks.AIR);
        helper.assertItemEntityPresent(Items.QUARTZ, CRYSTALLIZER, 1.0);
        helper.killAllEntities();
        helper.succeed();
    }

    private static AlchemyConfig config() {
        return ConfigModules.get(AlchemyConfig.class);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aCatalystTurnsIntoACrystalOfTheTanksAspect(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        crystallizer.setContents(ArcanaAspects.FIRE, 10);
        crystallizer.setItem(new ItemStack(Items.QUARTZ));
        int ticks = config().crystallizerTicks;
        helper.runAfterDelay(ticks - 5, () -> check(helper, crystallizer.getItem().is(Items.QUARTZ),
                "still quartz before its time"));
        helper.succeedWhen(() -> {
            check(helper, CrystalItem.getAspect(crystallizer.getItem()) == ArcanaAspects.FIRE, "a fire crystal");
            check(helper, crystallizer.getAmount() == 10 - config().crystallizerEssentia,
                    "using " + config().crystallizerEssentia + " fire, had " + crystallizer.getAmount());
            check(helper, crystallizer.getProgress() == 0, "and starting over");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void shortOfEssentiaItWaitsThenCarriesOn(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        crystallizer.setContents(ArcanaAspects.WATER, config().crystallizerEssentia - 1);
        crystallizer.setItem(new ItemStack(Items.QUARTZ));
        helper.runAfterDelay(config().crystallizerTicks + 10, () -> {
            check(helper, crystallizer.getItem().is(Items.QUARTZ) && crystallizer.getProgress() == 0,
                    "it waits with too little water");
            crystallizer.setContents(ArcanaAspects.WATER, config().crystallizerEssentia);
            helper.succeedWhen(() -> {
                check(helper, CrystalItem.getAspect(crystallizer.getItem()) == ArcanaAspects.WATER,
                        "with enough it makes a water crystal");
                check(helper, crystallizer.isEmpty(), "using all of it");
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void takingTheCatalystOffLosesItsProgress(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        crystallizer.setContents(ArcanaAspects.FIRE, 10);
        crystallizer.setItem(new ItemStack(Items.QUARTZ));
        helper.runAfterDelay(20, () -> {
            check(helper, crystallizer.getProgress() > 0, "working");
            crystallizer.takeItem();
            check(helper, crystallizer.getProgress() == 0, "lost when the quartz comes off");
            check(helper, crystallizer.getAmount() == 10, "and no essentia used");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void itsProgressReachesClientsForTheGoggles(GameTestHelper helper) {
        AspectCrystallizerBlockEntity crystallizer = place(helper);
        crystallizer.setItem(new ItemStack(Items.QUARTZ));
        check(helper, crystallizer.isWaiting(), "waiting with no essentia");
        crystallizer.setContents(ArcanaAspects.FIRE, 10);
        check(helper, !crystallizer.isWaiting(), "not once it has some");
        helper.runAfterDelay(config().crystallizerTicks / 2, () -> {
            check(helper, crystallizer.getUpdateTag().getInt("Progress") == crystallizer.getProgress(),
                    "the update clients get carries its progress");
            float fraction = crystallizer.progressFraction();
            check(helper, fraction > 0.3F && fraction < 0.7F, "about half way: " + fraction);
            helper.succeed();
        });
    }

    private static boolean close(AABB a, AABB b) {
        double e = 1e-6;
        return Math.abs(a.minX - b.minX) < e && Math.abs(a.minY - b.minY) < e && Math.abs(a.minZ - b.minZ) < e &&
                Math.abs(a.maxX - b.maxX) < e && Math.abs(a.maxY - b.maxY) < e && Math.abs(a.maxZ - b.maxZ) < e;
    }
}
