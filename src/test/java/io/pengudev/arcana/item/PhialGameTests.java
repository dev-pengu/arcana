package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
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

import java.util.List;
import java.util.UUID;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PhialGameTests {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPhialHoldsUpToEightOfOneAspect(GameTestHelper helper) {
        PhialItem phial = ArcanaItems.PHIAL.get();
        ItemStack three = phial.of(ArcanaAspects.FIRE, 3);
        check(PhialItem.getAspect(three) == ArcanaAspects.FIRE && PhialItem.getAmount(three) == 3, "3 fire");
        check(PhialItem.shownAmount(three) == 3, "shows 3 rows");
        ItemStack over = phial.of(ArcanaAspects.FIRE, 20);
        check(PhialItem.getAmount(over) == PhialItem.CAPACITY && PhialItem.CAPACITY == 8, "no more than 8");
        check(PhialItem.isEmpty(phial.of(ArcanaAspects.FIRE, 0)), "none is empty");
        check(PhialItem.isEmpty(phial.of(ArcanaAspects.EMPTY, 5)), "the empty aspect is empty");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void emptyPhialsStackTogether(GameTestHelper helper) {
        PhialItem phial = ArcanaItems.PHIAL.get();
        ItemStack emptied = phial.of(ArcanaAspects.FIRE, 0);
        check(ItemStack.isSameItemSameTags(emptied, new ItemStack(phial)), "an emptied phial is a plain one");
        check(!ItemStack.isSameItemSameTags(phial.of(ArcanaAspects.FIRE, 3), phial.of(ArcanaAspects.FIRE, 4)),
                "different amounts don't stack");
        check(PhialItem.shownAmount(new ItemStack(phial)) == 0, "empty shows no overlay");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyTheOverlayIsTintedInTheAspectsColour(GameTestHelper helper) {
        PhialItem phial = ArcanaItems.PHIAL.get();
        ItemStack fire = phial.of(ArcanaAspects.FIRE, 8);
        check(PhialItem.color(fire, 0) == -1, "glass untinted");
        check(PhialItem.color(fire, 1) == ArcanaAspects.FIRE.colors().get(PhialItem.TINT_SHADE_INDEX),
                "overlay in fire's colour");
        check(PhialItem.color(new ItemStack(phial), 1) == -1, "empty untinted");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFilledPhialIsNamedForItsAspect(GameTestHelper helper) {
        PhialItem phial = ArcanaItems.PHIAL.get();
        check(phial.getName(phial.of(ArcanaAspects.FIRE, 2)).getContents() instanceof TranslatableContents named &&
                (named.getKey().equals(PhialItem.NAMED_KEY) || named.getKey().equals(PhialItem.UNKNOWN_KEY)),
                "named for its aspect, or unknown");
        check(phial.getName(new ItemStack(phial)).getContents() instanceof TranslatableContents empty &&
                empty.getKey().equals(phial.getDescriptionId()), "an empty phial is just a phial");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCreativeTabHasAnEmptyPhialAndAFullOneOfEveryAspect(GameTestHelper helper) {
        List<ItemStack> stacks = ArcanaItems.PHIAL.get().creativeTabStacks();
        check(PhialItem.isEmpty(stacks.get(0)), "empty first");
        int aspects = 0;
        for (Aspect ignored : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            aspects++;
        }
        check(stacks.size() == aspects + 1, "one per aspect");
        check(stacks.stream().skip(1).allMatch(stack -> PhialItem.getAmount(stack) == PhialItem.CAPACITY), "full");
        helper.succeed();
    }

    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private static ServerPlayer player(GameTestHelper helper, ItemStack held) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    /** Right-clicks the block at {@link #AT} on the given face, as a player does. */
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

    private static ItemStack phial(Aspect aspect, int amount) {
        return ArcanaItems.PHIAL.get().of(aspect, amount);
    }

    private static void holds(ServerPlayer player, @Nullable Aspect aspect, int amount, String what) {
        ItemStack held = player.getMainHandItem();
        check(held.is(ArcanaItems.PHIAL.get()) && PhialItem.getAspect(held) == aspect &&
                PhialItem.getAmount(held) == (aspect == null ? 0 : amount),
                what + ": holding " + PhialItem.getAmount(held) + " " + PhialItem.getAspect(held));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEmptyPhialFillsFromAJarFromAnySide(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 20);
        ServerPlayer player = player(helper, new ItemStack(ArcanaItems.PHIAL.get()));
        click(helper, player, Direction.NORTH);
        holds(player, ArcanaAspects.FIRE, 8, "filled");
        check(jar.getAmount() == 12, "from the jar, left " + jar.getAmount());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPartPhialTopsUpAndPoursWhileSneaking(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 20);
        ServerPlayer player = player(helper, phial(ArcanaAspects.FIRE, 3));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.FIRE, 8, "topped up");
        check(jar.getAmount() == 15, "5 from the jar");

        player.setItemInHand(InteractionHand.MAIN_HAND, phial(ArcanaAspects.FIRE, 3));
        player.setShiftKeyDown(true);
        click(helper, player, Direction.UP);
        holds(player, null, 0, "poured while sneaking");
        check(jar.getAmount() == 18, "into the jar");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aFullPhialPoursAndOnlyWhatFits(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.FIRE, 0);
        ServerPlayer player = player(helper, phial(ArcanaAspects.FIRE, 8));
        click(helper, player, Direction.EAST);
        holds(player, null, 0, "emptied");
        check(jar.getAmount() == 8 && jar.getAspect() == ArcanaAspects.FIRE, "into the empty jar");

        jar.setContents(ArcanaAspects.FIRE, JarBlockEntity.CAPACITY - 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, phial(ArcanaAspects.FIRE, 8));
        click(helper, player, Direction.EAST);
        holds(player, ArcanaAspects.FIRE, 5, "the rest stays in the phial");
        check(jar.getAmount() == JarBlockEntity.CAPACITY, "jar full");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPhialWontMixAspects(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, ArcanaAspects.WATER, 20);
        ServerPlayer player = player(helper, phial(ArcanaAspects.FIRE, 3));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.FIRE, 3, "unchanged");
        check(jar.getAmount() == 20 && jar.getAspect() == ArcanaAspects.WATER, "jar unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPhialFromAStackGoesToTheInventory(GameTestHelper helper) {
        jar(helper, ArcanaAspects.FIRE, 20);
        ItemStack three = new ItemStack(ArcanaItems.PHIAL.get(), 3);
        ServerPlayer player = player(helper, three);
        click(helper, player, Direction.UP);
        check(player.getMainHandItem().getCount() == 2 && PhialItem.isEmpty(player.getMainHandItem()),
                "two empty left in hand");
        boolean found = false;
        for (ItemStack stack : player.getInventory().items) {
            found |= PhialItem.getAspect(stack) == ArcanaAspects.FIRE && PhialItem.getAmount(stack) == 8;
        }
        check(found, "the filled one in the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEmptyPhialDrawsFromAnAlembic(GameTestHelper helper) {
        helper.setBlock(AT, ArcanaBlocks.ALEMBIC.get());
        AlembicBlockEntity alembic = (AlembicBlockEntity) helper.getBlockEntity(AT);
        alembic.setContents(ArcanaAspects.AIR, 10);
        ServerPlayer player = player(helper, new ItemStack(ArcanaItems.PHIAL.get()));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.AIR, 8, "up to a phial's worth");
        check(alembic.getAmount() == 2, "2 left in the alembic, has " + alembic.getAmount());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPhialLeavesPipesAlone(GameTestHelper helper) {
        helper.setBlock(AT, ArcanaBlocks.ESSENTIA_PIPE.get());
        ServerPlayer player = player(helper, phial(ArcanaAspects.FIRE, 8));
        click(helper, player, Direction.UP);
        holds(player, ArcanaAspects.FIRE, 8, "nothing poured into a pipe");
        check(((EssentiaPipeBlockEntity) helper.getBlockEntity(AT)).isEmpty(), "pipe still empty");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPhialWontTouchALockedDevice(GameTestHelper helper) {
        helper.setBlock(AT, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
        AspectCrystallizerBlockEntity crystallizer = (AspectCrystallizerBlockEntity) helper.getBlockEntity(AT);
        crystallizer.setContents(ArcanaAspects.AIR, 10);
        ServerPlayer player = player(helper, new ItemStack(ArcanaItems.PHIAL.get()));
        click(helper, player, Direction.NORTH);
        holds(player, null, 0, "nothing drawn without the knowledge");
        check(crystallizer.getAmount() == 10, "crystallizer unchanged");
        helper.succeed();
    }
}
