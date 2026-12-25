package io.pengudev.arcana.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.network.packet.WornDiscountsPacket;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.wand.WornDiscounts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.vis.VisDiscount;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** The discounts of worn gear are kept until the gear changes, and sent to the player. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class WornDiscountGameTests {

    private static final VisDiscount GOGGLES = VisDiscount.additive(0.05F);

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + ", got " + actual);
        }
    }

    /**
     * A player as the server keeps one, not a fake player, so the cache is used. It has no connection, so nothing is
     * sent ({@code makeMockServerPlayerInLevel} crashes under Forge 1.20.1).
     */
    private static ServerPlayer player(GameTestHelper helper) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static void wear(ServerPlayer player, ItemStack stack) {
        ItemStack before = player.getItemBySlot(EquipmentSlot.HEAD);
        player.setItemSlot(EquipmentSlot.HEAD, stack);
        MinecraftForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(player, EquipmentSlot.HEAD, before, stack));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void discountsAreKeptUntilTheArmourChanges(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            checkEquals(helper, VisDiscount.NONE, WornDiscounts.get(player, ArcanaAspects.FIRE), "nothing worn");

            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
            checkEquals(helper, VisDiscount.NONE, WornDiscounts.get(player, ArcanaAspects.FIRE),
                    "kept until the change event");

            wear(player, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
            checkEquals(helper, GOGGLES, WornDiscounts.get(player, ArcanaAspects.FIRE), "goggles put on");
            checkEquals(helper, GOGGLES, WornDiscounts.get(player, ArcanaAspects.CHAOS), "for every primal");

            wear(player, ItemStack.EMPTY);
            checkEquals(helper, VisDiscount.NONE, WornDiscounts.get(player, ArcanaAspects.FIRE), "goggles off");
        } finally {
            WornDiscounts.remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theSyncPacketRoundTrips(GameTestHelper helper) {
        var discounts = Map.of(ArcanaAspects.FIRE.id(), GOGGLES,
                ArcanaAspects.ORDER.id(), VisDiscount.additive(0.1F).and(VisDiscount.multiplicative(0.5F)));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new WornDiscountsPacket(discounts).encode(buf);
        checkEquals(helper, discounts, WornDiscountsPacket.decode(buf).discounts(), "discounts");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aConfigChangeIsPickedUpWhenRecalculated(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        VisConfig config = ConfigModules.get(VisConfig.class);
        double goggles = config.gogglesVisDiscount;
        try {
            wear(player, new ItemStack(ArcanaItems.GOGGLES_OF_REVEALING.get()));
            config.gogglesVisDiscount = 0.25;
            checkEquals(helper, GOGGLES, WornDiscounts.get(player, ArcanaAspects.FIRE), "kept until recalculated");
            WornDiscounts.update(player);
            checkEquals(helper, VisDiscount.additive(0.25F), WornDiscounts.get(player, ArcanaAspects.FIRE),
                    "the new value");
        } finally {
            config.gogglesVisDiscount = goggles;
            WornDiscounts.remove(player);
        }
        helper.succeed();
    }
}
