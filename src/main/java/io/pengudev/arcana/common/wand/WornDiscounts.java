package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.WornDiscountsPacket;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.integration.ModIntegration;
import io.pengudev.arcana.integration.curios.CuriosCompat;
import io.pengudev.arcana.vis.VisDiscount;
import io.pengudev.arcana.vis.VisDiscounter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The vis discount of each primal from the {@link VisDiscounter} gear a player wears, in armour slots and Curios
 * slots. The server works it out again only when the player's armour or Curios change, they log in, or the vis
 * config changes, and sends it to the player; their client keeps what it was sent. Fake players, whose gear changes
 * without those events, have
 * it worked out every time.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WornDiscounts {

    private static final Map<UUID, Map<ResourceLocation, VisDiscount>> SERVER = new ConcurrentHashMap<>();
    private static volatile Map<ResourceLocation, VisDiscount> client = Map.of();

    /** Returns the discount of the primal from the gear the player wears. */
    public static VisDiscount get(Player player, PrimalAspect primal) {
        Map<ResourceLocation, VisDiscount> discounts;
        if (player.level().isClientSide) {
            discounts = client;
        } else if (player instanceof FakePlayer) {
            discounts = compute(player);
        } else {
            discounts = SERVER.computeIfAbsent(player.getUUID(), id -> compute(player));
        }
        return discounts.getOrDefault(primal.id(), VisDiscount.NONE);
    }

    /** Works out the player's discounts again, and sends them to the player if they changed. */
    public static void update(ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        Map<ResourceLocation, VisDiscount> discounts = compute(player);
        Map<ResourceLocation, VisDiscount> previous = SERVER.put(player.getUUID(), discounts);
        if (!discounts.equals(previous) && player.connection != null) {
            NetworkService.sendToPlayer(player, new WornDiscountsPacket(discounts));
        }
    }

    /**
     * Works out every online player's discounts again, on the server thread, when the vis config changes: the
     * goggles' discount is in it. Called once, at mod construction.
     */
    public static void updateOnConfigReload() {
        ConfigModules.onReload(VisConfig.class, () -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(() -> updateAll(server));
            }
        });
    }

    /** Works out every online player's discounts again. */
    public static void updateAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(WornDiscounts::update);
    }

    /** Forgets a player who logged out. */
    public static void remove(ServerPlayer player) {
        SERVER.remove(player.getUUID());
    }

    /** Keeps the discounts the server sent this client's player. */
    public static void setClient(Map<ResourceLocation, VisDiscount> discounts) {
        client = Map.copyOf(discounts);
    }

    /** Forgets this client's discounts, on leaving a world. */
    public static void clearClient() {
        client = Map.of();
    }

    /** The discount of each primal the entity's gear lowers; primals without one are left out. */
    static Map<ResourceLocation, VisDiscount> compute(LivingEntity entity) {
        List<ItemStack> gear = worn(entity);
        if (gear.isEmpty()) {
            return Map.of();
        }
        Map<ResourceLocation, VisDiscount> discounts = new LinkedHashMap<>();
        for (PrimalAspect primal : ArcaneCrafting.PRIMALS.get()) {
            VisDiscount discount = VisDiscount.NONE;
            for (ItemStack stack : gear) {
                discount = discount.and(((VisDiscounter) stack.getItem()).visDiscount(stack, entity, primal));
            }
            if (!discount.equals(VisDiscount.NONE)) {
                discounts.put(primal.id(), discount);
            }
        }
        return discounts;
    }

    /** Returns the {@link VisDiscounter} gear the entity wears, in its armour slots and Curios slots. */
    private static List<ItemStack> worn(LivingEntity entity) {
        List<ItemStack> worn = new ArrayList<>();
        for (ItemStack armour : entity.getArmorSlots()) {
            if (armour.getItem() instanceof VisDiscounter) {
                worn.add(armour);
            }
        }
        ModIntegration.CURIOS.callIfEnabled(
                () -> CuriosCompat.equipped(entity, stack -> stack.getItem() instanceof VisDiscounter))
                .ifPresent(worn::addAll);
        return worn;
    }
}
