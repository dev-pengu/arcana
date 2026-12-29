package io.pengudev.arcana.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaJar;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.JarBlockItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class JarItemGameTests {

    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static JarBlockItem item() {
        return (JarBlockItem) ArcanaBlocks.JAR.get().asItem();
    }

    private static ItemStack held(@Nullable Aspect aspect, int amount) {
        return item().withContents(new ItemStack(item()), aspect, amount);
    }

    private static ItemStack labelled(@Nullable Aspect label) {
        ItemStack stack = new ItemStack(item());
        CompoundTag tag = new CompoundTag();
        tag.putString("Side", "north");
        if (label != null && label.id() != null) {
            tag.putString("Aspect", label.id().toString());
        }
        stack.getOrCreateTagElement("BlockEntityTag").put(JarBlockEntity.TAG_LABEL, tag);
        return stack;
    }

    private static ServerPlayer player(GameTestHelper helper, ItemStack held) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    private static void click(GameTestHelper helper, ServerPlayer player, Direction face) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(AT)), face, helper.absolutePos(AT), false));
    }

    private static JarBlockEntity jar(GameTestHelper helper, Aspect aspect, int amount) {
        helper.setBlock(AT, ArcanaBlocks.JAR.get());
        JarBlockEntity jar = (JarBlockEntity) helper.getBlockEntity(AT);
        jar.setContents(aspect, amount);
        return jar;
    }

    private static void holds(ServerPlayer player, @Nullable Aspect aspect, int amount, String what) {
        ItemStack held = player.getMainHandItem();
        JarBlockItem item = item();
        check(held.is(item) && item.heldAspect(held) == aspect && item.heldAmount(held) == amount,
                what + ": holding " + item.heldAmount(held) + " " + item.heldAspect(held));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEmptiedJarStacksWithAPlainOne(GameTestHelper helper) {
        check(ItemStack.isSameItemSameTags(held(ArcanaAspects.FIRE, 0), new ItemStack(item())), "plain jar");
        check(item().heldAmount(held(ArcanaAspects.FIRE, 100)) == EssentiaJar.CAPACITY, "no more than 64");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEmptyJarFillsFromAnAlembic(GameTestHelper helper) {
        helper.setBlock(AT, ArcanaBlocks.ALEMBIC.get());
        AlembicBlockEntity alembic = (AlembicBlockEntity) helper.getBlockEntity(AT);
        alembic.setContents(ArcanaAspects.AIR, 10);
        ServerPlayer player = player(helper, new ItemStack(item()));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.AIR, 10, "all of it");
        check(alembic.getAmount() == 0, "alembic emptied");
        helper.assertBlockNotPresent(ArcanaBlocks.JAR.get(), AT.above());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aHeldJarFillsFromAJarAndPoursWhileSneaking(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 20);
        ServerPlayer player = player(helper, held(ArcanaAspects.FIRE, 50));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.FIRE, 64, "topped up");
        check(jar.getAmount() == 6, "14 from the jar, left " + jar.getAmount());

        player.setItemInHand(InteractionHand.MAIN_HAND, held(ArcanaAspects.FIRE, 10));
        player.setShiftKeyDown(true);
        click(helper, player, Direction.UP);
        holds(player, null, 0, "poured while sneaking");
        check(jar.getAmount() == 16, "into the jar");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFullHeldJarPours(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 0);
        ServerPlayer player = player(helper, held(ArcanaAspects.FIRE, EssentiaJar.CAPACITY));
        click(helper, player, Direction.NORTH);
        holds(player, null, 0, "emptied");
        check(jar.getAmount() == EssentiaJar.CAPACITY && jar.getAspect() == ArcanaAspects.FIRE, "into the jar");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aJarIsPlacedWhenNothingMoves(GameTestHelper helper) {
        jar(helper, ArcanaAspects.FIRE, 0);
        ServerPlayer player = player(helper, new ItemStack(item()));
        click(helper, player, Direction.UP);
        helper.assertBlockPresent(ArcanaBlocks.JAR.get(), AT.above());
        check(player.getMainHandItem().isEmpty(), "jar placed from the hand");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aLabelledJarOnlyTakesItsAspect(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.WATER, 20);
        ServerPlayer player = player(helper, labelled(ArcanaAspects.FIRE));
        click(helper, player, Direction.NORTH);
        check(jar.getAmount() == 20, "jar unchanged");
        helper.assertBlockPresent(ArcanaBlocks.JAR.get(), AT.north());
        check(((JarBlockEntity) helper.getBlockEntity(AT.north())).isEmpty(), "placed instead, empty");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aBlankLabelTakesTheFirstAspectAndKeepsItEmptied(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.WATER, 20);
        ServerPlayer player = player(helper, labelled(null));
        click(helper, player, Direction.NORTH);
        holds(player, ArcanaAspects.WATER, 20, "filled");
        check(item().heldAccepts(player.getMainHandItem(), ArcanaAspects.WATER) &&
                !item().heldAccepts(player.getMainHandItem(), ArcanaAspects.FIRE), "label took water");

        player.setShiftKeyDown(true);
        click(helper, player, Direction.NORTH);
        holds(player, null, 0, "poured back");
        check(jar.getAmount() == 20, "back in the jar");
        check(!item().heldAccepts(player.getMainHandItem(), ArcanaAspects.FIRE), "label kept emptied");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFullVoidJarKeepsTaking(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 30);
        JarBlockItem voidJar = (JarBlockItem) ArcanaBlocks.VOID_JAR.get().asItem();
        ServerPlayer player = player(helper,
                voidJar.withContents(new ItemStack(voidJar), ArcanaAspects.FIRE, EssentiaJar.CAPACITY));
        click(helper, player, Direction.UP);
        check(voidJar.heldAmount(player.getMainHandItem()) == EssentiaJar.CAPACITY, "still full");
        check(jar.getAmount() == 0, "the rest destroyed, jar left " + jar.getAmount());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCreativeJarIsJustPlaced(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 20);
        ServerPlayer player = player(helper, new ItemStack(ArcanaBlocks.CREATIVE_JAR.get()));
        click(helper, player, Direction.UP);
        check(jar.getAmount() == 20, "jar unchanged");
        helper.assertBlockPresent(ArcanaBlocks.CREATIVE_JAR.get(), AT.above());
        helper.succeed();
    }
}
