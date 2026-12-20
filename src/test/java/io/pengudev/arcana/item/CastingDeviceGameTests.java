package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.item.CastingDeviceItem;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.module.WandAPI;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.DeviceStats;
import io.pengudev.arcana.wand.DeviceType;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Objects;

/** Casting device stats, Arcana's registered parts, and the parts kept on a device's stack. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CastingDeviceGameTests {

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static void checkThrows(GameTestHelper helper, Runnable action, String what) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        helper.fail(what + " should have thrown");
    }

    /** Greatwood (25 vis, 2 difficulty) with gold caps (25 vis, 15 complexity), scaled by each type. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void statsScaleByDeviceType(GameTestHelper helper) {
        checkEquals(helper, new DeviceStats(50, 15, 2),
                DeviceType.WAND.stats(ArcanaParts.GREATWOOD, ArcanaParts.GOLD), "wand");
        checkEquals(helper, new DeviceStats(125, 15, 2),
                DeviceType.STAFF.stats(ArcanaParts.GREATWOOD, ArcanaParts.GOLD), "staff");
        checkEquals(helper, new DeviceStats(75, 0, 0),
                DeviceType.SCEPTER.stats(ArcanaParts.GREATWOOD, ArcanaParts.GOLD), "scepter");
        checkEquals(helper, new DeviceStats(37, 30, 6),
                DeviceType.GAUNTLET.stats(ArcanaParts.GREATWOOD, ArcanaParts.GOLD), "gauntlet");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void arcanasPartsAreRegistered(GameTestHelper helper) {
        WandAPI wand = ArcanaAPI.get().wand();
        checkEquals(helper, ArcanaParts.CORES.size(), wand.cores().size(), "cores");
        checkEquals(helper, ArcanaParts.CAPS.size(), wand.caps().size(), "caps");
        checkEquals(helper, ArcanaParts.SILVERWOOD, wand.getCore(Constants.resource("silverwood")), "silverwood");
        checkEquals(helper, ArcanaParts.VOID, wand.getCap(Constants.resource("void")), "void cap");
        checkEquals(helper, ArcanaParts.WAND_FOCUS, wand.getFocus(Constants.resource("wand_focus")), "wand focus");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void deviceStackKeepsItsParts(GameTestHelper helper) {
        WandAPI wand = ArcanaAPI.get().wand();
        ItemStack staff = wand.createDevice(ArcanaWandItems.STAFF.get(), ArcanaParts.SILVERWOOD, ArcanaParts.THAUMIUM);
        checkEquals(helper, ArcanaParts.SILVERWOOD, wand.getCore(staff), "core");
        checkEquals(helper, ArcanaParts.THAUMIUM, wand.getCap(staff), "cap");
        checkEquals(helper, null, wand.getFocus(staff), "focus before");
        checkEquals(helper, new DeviceStats(425, 25, 10), wand.getStats(staff), "stats");

        wand.setFocus(staff, ArcanaParts.WAND_FOCUS);
        checkEquals(helper, ArcanaParts.WAND_FOCUS, wand.getFocus(staff), "focus");
        wand.setFocus(staff, null);
        checkEquals(helper, null, wand.getFocus(staff), "focus removed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void devicesRefuseWhatTheyCantTake(GameTestHelper helper) {
        WandAPI wand = ArcanaAPI.get().wand();
        checkThrows(helper,
                () -> wand.createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.GREATWOOD, ArcanaParts.VOID),
                "a tier 3 cap on a tier 1 core");
        ItemStack scepter = wand.createDevice(ArcanaWandItems.SCEPTER.get(), ArcanaParts.GREATWOOD, ArcanaParts.GOLD);
        checkThrows(helper, () -> wand.setFocus(scepter, ArcanaParts.WAND_FOCUS), "a focus on a scepter");
        checkThrows(helper, () -> wand.setFocus(new ItemStack(Items.STICK), ArcanaParts.WAND_FOCUS),
                "a focus on a stick");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void notADeviceHasNoParts(GameTestHelper helper) {
        WandAPI wand = ArcanaAPI.get().wand();
        ItemStack stick = new ItemStack(Items.STICK);
        stick.getOrCreateTag().putString("core", "arcana:greatwood");
        checkEquals(helper, null, wand.getCore(stick), "core on a stick");
        checkEquals(helper, null, wand.getStats(new ItemStack(ArcanaWandItems.WAND.get())), "stats of a bare wand");
        CastingDeviceItem device = ArcanaWandItems.WAND.get();
        check(helper, device.canCraft() && device.canCastSpells() && device.canHoldFocus(),
                "a wand can craft, cast and hold a focus");
        helper.succeed();
    }

    private static VisHandler vis(GameTestHelper helper, ItemStack stack) {
        VisHandler vis = stack.getCapability(VisHandler.CAPABILITY).resolve().orElse(null);
        if (vis == null) {
            helper.fail(stack + " has no vis capability");
        }
        return vis;
    }

    /** A greatwood wand with gold caps holds 50 of each primal. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void visIsKeptPerPrimalUpToCapacity(GameTestHelper helper) {
        ItemStack device = ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.GREATWOOD,
                ArcanaParts.GOLD);
        VisHandler vis = vis(helper, device);
        checkEquals(helper, 50, vis.getCapacity(ArcanaAspects.FIRE), "capacity");
        checkEquals(helper, 6, vis.getAspects().size(), "vis aspects");
        check(helper, vis.getVis().isEmpty(), "a new device holds no vis");

        checkEquals(helper, 30F, vis.insert(ArcanaAspects.FIRE, 30, true), "fire that would be added");
        checkEquals(helper, 0F, vis.getVis(ArcanaAspects.FIRE), "fire held after simulating");
        checkEquals(helper, 30F, vis.insert(ArcanaAspects.FIRE, 30, false), "fire added");
        checkEquals(helper, 20F, vis.insert(ArcanaAspects.FIRE, 30, false), "fire added past capacity");
        checkEquals(helper, 50F, vis.getVis(ArcanaAspects.FIRE), "fire held");
        checkEquals(helper, 0F, vis.getVis(ArcanaAspects.WATER), "water held");

        checkEquals(helper, 50F, vis.extract(ArcanaAspects.FIRE, 80, false), "fire taken");
        checkEquals(helper, 0F, vis.getVis(ArcanaAspects.FIRE), "fire left");
        check(helper, device.getTag() == null || !device.getTag().contains("vis"), "an empty device keeps no vis tag");

        checkEquals(helper, 0, vis.getCapacity(ArcanaAspects.METAL), "capacity for a compound aspect");
        checkEquals(helper, 0F, vis.insert(ArcanaAspects.METAL, 1, false), "a compound aspect added");
        checkThrows(helper, () -> vis.insert(ArcanaAspects.AIR, -1, false), "adding a negative amount");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void consumingVisIsAllOrNothing(GameTestHelper helper) {
        ItemStack device = ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.GREATWOOD,
                ArcanaParts.GOLD);
        VisHandler vis = vis(helper, device);
        vis.insert(ArcanaAspects.AIR, 10, false);
        vis.insert(ArcanaAspects.EARTH, 4, false);

        AspectList tooMuch = AspectList.of(new AspectStack(ArcanaAspects.AIR, 5),
                new AspectStack(ArcanaAspects.EARTH, 5));
        check(helper, !vis.consume(tooMuch), "a cost the device can't meet");
        checkEquals(helper, 10F, vis.getVis(ArcanaAspects.AIR), "air after a failed cost");

        AspectList cost = AspectList.of(new AspectStack(ArcanaAspects.AIR, 2.5F),
                new AspectStack(ArcanaAspects.EARTH, 4));
        check(helper, vis.consume(cost), "a cost the device can meet");
        checkEquals(helper, 7.5F, vis.getVis(ArcanaAspects.AIR), "air after the cost");
        checkEquals(helper, 0F, vis.getVis(ArcanaAspects.EARTH), "earth after the cost");

        check(helper, !vis.has(AspectList.of(new AspectStack(ArcanaAspects.METAL, 1))),
                "a cost in a compound aspect is never met");
        helper.succeed();
    }

    /** The vis is in the stack's tag, so it is kept when the stack is copied, as when it's saved or synced. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void visIsKeptByACopy(GameTestHelper helper) {
        ItemStack device = ArcanaAPI.get().wand().createDevice(ArcanaWandItems.SCEPTER.get(), ArcanaParts.GREATWOOD,
                ArcanaParts.GOLD);
        vis(helper, device).insert(ArcanaAspects.ORDER, 12, false);
        VisHandler copy = vis(helper, device.copy());
        checkEquals(helper, 75, copy.getCapacity(ArcanaAspects.ORDER), "a scepter's capacity");
        checkEquals(helper, 12F, copy.getVis(ArcanaAspects.ORDER), "order in the copy");
        check(helper, !new ItemStack(Items.STICK).getCapability(VisHandler.CAPABILITY).isPresent(),
                "a stick holds no vis");
        helper.succeed();
    }
}
