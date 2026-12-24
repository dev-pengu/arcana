package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.Objects;
import java.util.UUID;

/** Essences: crystals of one main aspect plus aura. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class EssenceGameTests {

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    private static AspectList aspectsOf(ItemStack stack) {
        return ArcanaAPI.get().aspect().getAspectsForStack(stack);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEssenceHoldsItsAspectAndAura(GameTestHelper helper) {
        ItemStack fire = ArcanaItems.ESSENCE.get().of(ArcanaAspects.FIRE);
        check(helper, EssenceItem.getAspect(fire) == ArcanaAspects.FIRE, "its main aspect is fire");
        checkEquals(helper,
                AspectList.of(new AspectStack(ArcanaAspects.FIRE, 2), new AspectStack(ArcanaAspects.AURA, 2)),
                aspectsOf(fire), "an essence of fire");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anEssenceOfAuraHoldsFourAura(GameTestHelper helper) {
        checkEquals(helper, AspectList.of(new AspectStack(ArcanaAspects.AURA, 4)),
                aspectsOf(ArcanaItems.ESSENCE.get().of(ArcanaAspects.AURA)), "an essence of aura");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPlainEssenceHoldsNothing(GameTestHelper helper) {
        ItemStack plain = new ItemStack(ArcanaItems.ESSENCE.get());
        checkEquals(helper, AspectList.EMPTY, aspectsOf(plain), "an essence with no aspect");
        checkEquals(helper, 0xFFFFFF, EssenceItem.color(plain), "an essence with no aspect is untinted");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void essencesAreTintedAndNamedByTheirMainAspect(GameTestHelper helper) {
        ItemStack water = ArcanaItems.ESSENCE.get().of(ArcanaAspects.WATER);
        checkEquals(helper, ArcanaAspects.WATER.colors().get(EssenceItem.TINT_SHADE_INDEX), EssenceItem.color(water),
                "tint");
        checkEquals(helper, ArcanaAspects.WATER.colors().get(EssenceItem.TINT_SHADE_INDEX),
                EssenceItem.color(ArcanaItems.ESSENCE.get().of(ArcanaAspects.WATER)), "tint ignores the aura");
        checkEquals(helper, Component.translatable(EssenceItem.NAMED_KEY, ArcanaAspects.WATER.getDescription()),
                water.getHoverName(), "name");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void essencesCannotBeScanned(GameTestHelper helper) {
        check(helper, ArcanaAPI.get().scanning().getTargets(ArcanaItems.ESSENCE.get().of(ArcanaAspects.FIRE)).isEmpty(),
                "an essence has nothing to scan");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void scanningAnEssenceDoesNothing(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_essence_test"));
        ScanResult result = ArcanaAPI.get().scanning().scan(player, ArcanaItems.ESSENCE.get().of(ArcanaAspects.FIRE));
        checkEquals(helper, Outcome.NOT_SCANNABLE, result.outcome(), "scanning an essence");
        checkEquals(helper, AspectList.EMPTY, result.points(), "points");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCreativeTabHasAnEssenceOfEveryAspect(GameTestHelper helper) {
        var stacks = ArcanaItems.ESSENCE.get().creativeTabStacks();
        check(helper, stacks.stream().anyMatch(s -> EssenceItem.getAspect(s) == ArcanaAspects.FIRE), "fire");
        check(helper, stacks.stream().anyMatch(s -> EssenceItem.getAspect(s) == ArcanaAspects.AURA), "aura");
        check(helper, stacks.stream().allMatch(s -> EssenceItem.getAspect(s) != null), "each has an aspect");
        helper.succeed();
    }
}
