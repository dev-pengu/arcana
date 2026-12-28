package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.alchemy.EssentiaJar;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.JarBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.menu.CreativeJarMenu;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Essentia jars. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class JarGameTests {

    private static final BlockPos JAR = new BlockPos(1, 2, 1);

    private static JarBlockEntity jar(GameTestHelper helper) {
        BlockEntity found = helper.getBlockEntity(JAR);
        if (!(found instanceof JarBlockEntity jar)) {
            throw new IllegalStateException("no jar at " + JAR);
        }
        return jar;
    }

    /** Clicks a side of the jar, as a player would. */
    private static void click(GameTestHelper helper, Player player, Direction side) {
        BlockPos pos = helper.absolutePos(JAR);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.3), side, pos, false);
        helper.getBlockState(JAR).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aJarItemsTooltipNamesItsEssentia(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        jar(helper).setContents(ArcanaAspects.FIRE, 10);
        ItemStack filled = new ItemStack(ArcanaBlocks.JAR.get());
        BlockItem.setBlockEntityData(filled, ArcanaBlockEntities.JAR.get(), jar(helper).saveWithoutMetadata());
        List<Component> tooltip = new ArrayList<>();
        ArcanaBlocks.JAR.get().appendHoverText(filled, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
        check(helper, tooltip.size() == 1 &&
                tooltip.get(0).getString().equals(ArcanaAspects.FIRE.getDescription().getString()), "names fire");
        List<Component> empty = new ArrayList<>();
        ArcanaBlocks.JAR.get().appendHoverText(new ItemStack(ArcanaBlocks.JAR.get()), helper.getLevel(), empty,
                TooltipFlag.NORMAL);
        check(helper, empty.isEmpty(), "an empty jar says nothing");
        helper.succeed();
    }

    // Creative jars

    private static Player creativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.getAbilities().instabuild = true;
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCreativeJarIsAlwaysFull(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.CREATIVE_JAR.get());
        JarBlockEntity jar = jar(helper);
        check(helper, jar.extract(ArcanaAspects.FIRE, 5, Direction.UP, false) == 0, "nothing before it's chosen");
        jar.setCreativeAspect(ArcanaAspects.FIRE);
        check(helper, jar.extract(ArcanaAspects.FIRE, 50, Direction.UP, false) == 50, "gives what's asked");
        check(helper, jar.extract(ArcanaAspects.FIRE, 50, Direction.UP, false) == 50, "and again");
        check(helper, jar.getAmount() == EssentiaJar.CAPACITY, "and stays full");
        check(helper, jar.insert(ArcanaAspects.FIRE, 7, Direction.UP, false) == 7, "takes its own and voids it");
        check(helper, jar.getAmount() == EssentiaJar.CAPACITY, "still just full");
        check(helper, jar.insert(ArcanaAspects.WATER, 7, Direction.UP, false) == 0, "but no other");
        check(helper, jar.extract(ArcanaAspects.FIRE, 5, Direction.NORTH, false) == 0, "only from the top");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCreativeJarTakesNoLabelAndCannotBeDumped(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.CREATIVE_JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setCreativeAspect(ArcanaAspects.FIRE);
        Player player = creativePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArcanaItems.JAR_LABEL.get()));
        click(helper, player, Direction.NORTH);
        check(helper, !jar.hasLabel(), "no label");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        click(helper, player, Direction.NORTH);
        check(helper, jar.getAmount() == EssentiaJar.CAPACITY, "not dumped");
        check(helper, !(helper.getBlockState(JAR.above()).getBlock() instanceof TaintedGooBlock), "no goo");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void creativePlayersPickACreativeJarsAspect(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.CREATIVE_JAR.get());
        JarBlockEntity jar = jar(helper);
        Player creative = creativePlayer(helper);
        CreativeJarMenu menu = new CreativeJarMenu(0, creative.getInventory(), jar);
        check(helper, menu.clickMenuButton(creative, CreativeJarMenu.buttonFor(ArcanaAspects.WATER)), "picked");
        check(helper, jar.getAspect() == ArcanaAspects.WATER && jar.getAmount() == EssentiaJar.CAPACITY,
                "full of water");
        Player survival = helper.makeMockSurvivalPlayer();
        check(helper, !menu.clickMenuButton(survival, CreativeJarMenu.buttonFor(ArcanaAspects.FIRE)),
                "survival players can't pick");
        check(helper, jar.getAspect() == ArcanaAspects.WATER, "still water");
        check(helper, menu.clickMenuButton(creative, CreativeJarMenu.EMPTY_BUTTON) && jar.isEmpty(), "emptied");
        check(helper, !menu.clickMenuButton(creative, CreativeJarMenu.choices().size() + 1), "no such button");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void everyKindIsAJar(GameTestHelper helper) {
        for (Block block : List.of(ArcanaBlocks.JAR.get(), ArcanaBlocks.PRESSURE_JAR.get(),
                ArcanaBlocks.SECURE_JAR.get(), ArcanaBlocks.VACUUM_JAR.get(), ArcanaBlocks.VOID_JAR.get(),
                ArcanaBlocks.CREATIVE_JAR.get())) {
            helper.setBlock(JAR, block);
            check(helper, ArcanaAPI.get().alchemy().getJar(helper.getLevel(), helper.absolutePos(JAR)) != null,
                    block + " is a jar through the API");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void essentiaOnlyGoesInThroughTheTop(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                check(helper, jar.insert(ArcanaAspects.FIRE, 10, side, false) == 0, "nothing in from " + side);
            }
        }
        check(helper, jar.insert(ArcanaAspects.FIRE, 10, Direction.UP, true) == 10 && jar.isEmpty(),
                "simulating changes nothing");
        check(helper, jar.insert(ArcanaAspects.FIRE, 10, Direction.UP, false) == 10, "10 in from the top");
        check(helper, jar.insert(ArcanaAspects.WATER, 10, Direction.UP, false) == 0, "one aspect at a time");
        check(helper, jar.insert(ArcanaAspects.FIRE, 100, Direction.UP, false) == EssentiaJar.CAPACITY - 10,
                "fills only to 64");
        check(helper, jar.getAmount() == EssentiaJar.CAPACITY && jar.getAspect() == ArcanaAspects.FIRE,
                "holds 64 fire");
        check(helper, jar.comparatorSignal() == 15, "a full jar gives a full signal");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void essentiaOnlyComesOutThroughTheTop(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.FIRE, 10);
        jar.applyLabel(Direction.NORTH);
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                check(helper, jar.extract(ArcanaAspects.FIRE, 5, side, false) == 0, "nothing out from " + side);
            }
        }
        check(helper, jar.extract(ArcanaAspects.WATER, 5, Direction.UP, false) == 0, "only the aspect it holds");
        check(helper, jar.extract(ArcanaAspects.FIRE, 4, Direction.UP, true) == 4 && jar.getAmount() == 10,
                "simulating changes nothing");
        check(helper, jar.extract(ArcanaAspects.FIRE, 4, Direction.UP, false) == 4 && jar.getAmount() == 6,
                "4 out from the top");
        check(helper, jar.extract(ArcanaAspects.FIRE, 100, Direction.UP, false) == 6, "no more than it holds");
        check(helper, jar.isEmpty() && jar.getAspect() == Aspect.EMPTY, "emptied");
        check(helper, jar.getLabelAspect() == ArcanaAspects.FIRE &&
                jar.insert(ArcanaAspects.WATER, 1, Direction.UP, false) == 0, "the label still filters");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aLabelTakesTheAspectAndKeepsIt(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.FIRE, 5);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArcanaItems.JAR_LABEL.get(), 2));
        click(helper, player, Direction.EAST);
        check(helper, jar.getLabelSide() == Direction.EAST, "labelled on the side clicked");
        check(helper, jar.getLabelAspect() == ArcanaAspects.FIRE, "the label takes the jar's aspect");
        check(helper, player.getMainHandItem().getCount() == 1, "uses up a label");
        click(helper, player, Direction.WEST);
        check(helper, jar.getLabelSide() == Direction.EAST && player.getMainHandItem().getCount() == 1,
                "one label to a jar");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        click(helper, player, Direction.NORTH);
        check(helper, jar.isEmpty() && jar.getLabelAspect() == ArcanaAspects.FIRE,
                "dumping it keeps the label's aspect");
        check(helper, jar.insert(ArcanaAspects.WATER, 5, Direction.UP, false) == 0, "and only takes fire");
        check(helper, jar.insert(ArcanaAspects.FIRE, 5, Direction.UP, false) == 5, "fire still goes in");
        clearGoo(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aBlankLabelTakesTheFirstAspectPutIn(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArcanaItems.JAR_LABEL.get()));
        click(helper, player, Direction.UP);
        check(helper, jar.hasLabel() && jar.getLabelSide().getAxis().isHorizontal(),
                "clicking the top labels a side");
        check(helper, jar.getLabelAspect() == null, "an empty jar's label is blank");
        jar.insert(ArcanaAspects.ORDER, 3, Direction.UP, false);
        check(helper, jar.getLabelAspect() == ArcanaAspects.ORDER, "until essentia goes in");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFilteredLabelSetsAnEmptyJarsAspect(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, ArcanaItems.JAR_LABEL.get().of(ArcanaAspects.FIRE));
        click(helper, player, Direction.EAST);
        check(helper, jar.getLabelSide() == Direction.EAST && jar.getLabelAspect() == ArcanaAspects.FIRE,
                "filtered to fire before any essentia");
        check(helper, player.getMainHandItem().isEmpty(), "uses up the label");
        check(helper, jar.insert(ArcanaAspects.WATER, 5, Direction.UP, false) == 0, "water refused");
        check(helper, jar.insert(ArcanaAspects.FIRE, 5, Direction.UP, false) == 5, "fire goes in");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFilteredLabelOnlyGoesOnAnEmptyJar(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.WATER, 5);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, ArcanaItems.JAR_LABEL.get().of(ArcanaAspects.FIRE));
        click(helper, player, Direction.EAST);
        check(helper, !jar.hasLabel(), "no label on a jar holding essentia");
        check(helper, player.getMainHandItem().getCount() == 1, "the label stays in hand");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFilteredLabelComesOffPlain(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, ArcanaItems.JAR_LABEL.get().of(ArcanaAspects.FIRE));
        click(helper, player, Direction.SOUTH);
        player.setShiftKeyDown(true);
        click(helper, player, Direction.SOUTH);
        check(helper, !jar.hasLabel(), "the label comes off");
        boolean plain = false;
        for (ItemStack stack : player.getInventory().items) {
            plain |= stack.is(ArcanaItems.JAR_LABEL.get()) && JarLabelItem.getAspect(stack) == null;
        }
        check(helper, plain, "as a plain label");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void sneakingOnTheLabelTakesItOff(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.FIRE, 5);
        jar.applyLabel(Direction.SOUTH);
        Player player = helper.makeMockSurvivalPlayer();
        player.setShiftKeyDown(true);
        click(helper, player, Direction.SOUTH);
        check(helper, !jar.hasLabel(), "the label comes off");
        check(helper, jar.getAmount() == 5, "the essentia stays");
        check(helper, player.getInventory().countItem(ArcanaItems.JAR_LABEL.get()) == 1, "the player gets it back");
        check(helper, jar.insert(ArcanaAspects.FIRE, 1, Direction.UP, false) == 1, "it fills as before");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void sneakingElsewherePoursItOutAsGoo(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.FIRE, 64);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArcanaItems.JAR_LABEL.get()));
        player.setShiftKeyDown(true);
        click(helper, player, Direction.NORTH);
        check(helper, jar.getAmount() == 64, "not with something in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, player, Direction.UP);
        check(helper, jar.isEmpty() && jar.getAspect() == Aspect.EMPTY, "poured out");
        check(helper, helper.getBlockState(JAR.above()).is(TaintedGoo.block(GooForm.GAS)),
                "fire wasted as gas above the jar");
        clearGoo(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aBrokenJarKeepsItsEssentiaAndLabel(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.VOID_JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.WATER, 40);
        jar.applyLabel(Direction.WEST);
        helper.getLevel().destroyBlock(helper.absolutePos(JAR), true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(JAR)).inflate(2));
        check(helper, drops.size() == 1 && drops.get(0).getItem().is(ArcanaBlocks.VOID_JAR.asItem()),
                "drops itself, got " + drops);
        ItemStack dropped = drops.get(0).getItem();
        drops.forEach(ItemEntity::discard);

        helper.setBlock(JAR, ArcanaBlocks.VOID_JAR.get());
        BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(JAR), dropped);
        JarBlockEntity placed = jar(helper);
        check(helper, placed.getAspect() == ArcanaAspects.WATER && placed.getAmount() == 40,
                "placed again with its water, got " + placed.getAmount() + " " + placed.getAspect());
        check(helper, placed.hasLabel() && placed.getLabelAspect() == ArcanaAspects.WATER, "and its label");

        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        helper.getLevel().destroyBlock(helper.absolutePos(JAR), true);
        List<ItemEntity> empty = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(JAR)).inflate(2));
        check(helper, empty.size() == 1 && !empty.get(0).getItem().hasTag(),
                "an empty jar drops a plain jar, which stacks");
        empty.forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itSendsItsContentsToClients(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.ORDER, 12);
        jar.applyLabel(Direction.NORTH);
        JarBlockEntity copy = new JarBlockEntity(helper.absolutePos(JAR), helper.getBlockState(JAR));
        copy.load(jar.getUpdateTag());
        check(helper, copy.getAspect() == ArcanaAspects.ORDER && copy.getAmount() == 12, "contents sync");
        check(helper, copy.getLabelSide() == Direction.NORTH && copy.getLabelAspect() == ArcanaAspects.ORDER,
                "label syncs");
        check(helper, JarBlock.labelSide(Direction.EAST, helper.makeMockPlayer()) == Direction.EAST,
                "a side click labels that side");
        helper.succeed();
    }

    /** A stand-in for a pipe: holds any amount of any aspect. */
    private static final class Pipe implements EssentiaHandler {

        private final Map<Aspect, Integer> held = new LinkedHashMap<>();

        @Override
        public Set<Aspect> getAspects() {
            return held.keySet();
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            if (!simulate) {
                held.merge(aspect, amount, Integer::sum);
            }
            return amount;
        }

        @Override
        public int extract(Aspect aspect, int amount, boolean simulate) {
            int taken = Math.min(amount, held.getOrDefault(aspect, 0));
            if (!simulate && taken > 0) {
                held.merge(aspect, -taken, Integer::sum);
                held.remove(aspect, 0);
            }
            return taken;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aVoidJarDestroysWhatDoesNotFit(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.VOID_JAR.get());
        JarBlockEntity jar = jar(helper);
        check(helper, jar.voidsExcess() && !jar.isSecure(), "a void jar voids");
        jar.setContents(ArcanaAspects.FIRE, 60);
        check(helper, jar.insert(ArcanaAspects.FIRE, 10, Direction.UP, false) == 10, "takes all 10");
        check(helper, jar.getAmount() == EssentiaJar.CAPACITY, "but holds only 64");
        check(helper, jar.insert(ArcanaAspects.FIRE, 10, Direction.UP, false) == 10, "and keeps taking it full");
        check(helper, jar.insert(ArcanaAspects.WATER, 10, Direction.UP, false) == 0, "only of its own aspect");
        check(helper, jar.insert(ArcanaAspects.FIRE, 10, Direction.NORTH, false) == 0, "only from the top");

        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity normal = jar(helper);
        normal.setContents(ArcanaAspects.FIRE, 60);
        check(helper, !normal.voidsExcess() && normal.insert(ArcanaAspects.FIRE, 10, Direction.UP, false) == 4,
                "a normal jar takes only what fits");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyTheSecureJarIsSecure(GameTestHelper helper) {
        for (Block block : List.of(ArcanaBlocks.JAR.get(), ArcanaBlocks.PRESSURE_JAR.get(),
                ArcanaBlocks.VACUUM_JAR.get(), ArcanaBlocks.VOID_JAR.get())) {
            helper.setBlock(JAR, block);
            check(helper, !jar(helper).isSecure(), block + " isn't secure");
        }
        helper.setBlock(JAR, ArcanaBlocks.SECURE_JAR.get());
        check(helper, jar(helper).isSecure(), "a secure jar is");
        check(helper, helper.getBlockState(JAR).getTicker(helper.getLevel(), ArcanaBlockEntities.JAR.get()) == null,
                "and doesn't tick on the server, having nothing to do");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aVacuumJarPullsFromAbove(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.VACUUM_JAR.get());
        JarBlockEntity jar = jar(helper);
        Pipe pipe = new Pipe();
        pipe.insert(ArcanaAspects.ORDER, 10, false);
        jar.transfer(pipe, 4);
        check(helper, jar.getAspect() == ArcanaAspects.ORDER && jar.getAmount() == 4, "pulls 4 order");
        pipe.insert(ArcanaAspects.FIRE, 10, false);
        jar.transfer(pipe, 4);
        jar.transfer(pipe, 4);
        check(helper, jar.getAmount() == 10 && pipe.extract(ArcanaAspects.FIRE, 10, true) == 10,
                "only the aspect it holds, and no more than there is");

        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        helper.setBlock(JAR, ArcanaBlocks.VACUUM_JAR.get());
        JarBlockEntity labelled = jar(helper);
        labelled.applyLabel(Direction.NORTH);
        Pipe mixed = new Pipe();
        mixed.insert(ArcanaAspects.ORDER, 5, false);
        mixed.insert(ArcanaAspects.FIRE, 5, false);
        labelled.transfer(mixed, 4);
        check(helper, labelled.getAspect() == ArcanaAspects.ORDER, "an empty jar pulls the first on offer");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPressurizedJarPushesUp(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.PRESSURE_JAR.get());
        JarBlockEntity jar = jar(helper);
        jar.setContents(ArcanaAspects.WATER, 6);
        Pipe pipe = new Pipe();
        jar.transfer(pipe, 4);
        check(helper, jar.getAmount() == 2 && pipe.extract(ArcanaAspects.WATER, 99, true) == 4, "pushes 4 water");
        jar.transfer(pipe, 4);
        check(helper, jar.isEmpty() && pipe.extract(ArcanaAspects.WATER, 99, true) == 6, "then the last 2");

        helper.setBlock(JAR, ArcanaBlocks.JAR.get());
        JarBlockEntity normal = jar(helper);
        normal.setContents(ArcanaAspects.WATER, 6);
        normal.transfer(pipe, 4);
        check(helper, normal.getAmount() == 6, "a normal jar leaves it to pipes");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void jarsDoNotReachIntoTheBottomOfAJarAbove(GameTestHelper helper) {
        helper.setBlock(JAR, ArcanaBlocks.VACUUM_JAR.get());
        helper.setBlock(JAR.above(), ArcanaBlocks.JAR.get());
        JarBlockEntity upper = (JarBlockEntity) Objects.requireNonNull(helper.getBlockEntity(JAR.above()));
        upper.setContents(ArcanaAspects.FIRE, 20);
        check(helper, upper.getCapability(EssentiaHandler.CAPABILITY, Direction.DOWN).resolve().isEmpty() &&
                upper.getCapability(EssentiaHandler.CAPABILITY, Direction.UP).isPresent(),
                "a jar is reached only through its top");
        helper.runAfterDelay(20, () -> {
            check(helper, jar(helper).isEmpty() && upper.getAmount() == 20, "so nothing moves between them");
            helper.succeed();
        });
    }

    private static void clearGoo(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(JAR.offset(-3, -1, -3), JAR.offset(3, 8, 3))) {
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
