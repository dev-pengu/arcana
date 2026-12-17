package io.pengudev.arcana.server.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ResearchPointsPacket;
import io.pengudev.arcana.common.research.ResearchPoints;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.module.ResearchPointsAPI.CombineResult;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Changes and reads players' research points on the server. Every change is saved with the world
 * and sent to the player: all their points when they log in or are reset, and after that only the
 * aspects that changed. See {@link ResearchPointsPacket}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchPointsManager {

    public static Map<ResourceLocation, Integer> points(ServerPlayer player) {
        return pointsOf(player).all();
    }

    public static int get(ServerPlayer player, Aspect aspect) {
        ResourceLocation id = aspect.id();
        return id == null ? 0 : pointsOf(player).get(id);
    }

    public static int add(ServerPlayer player, Aspect aspect, int amount) {
        ResourceLocation id = aspect.id();
        if (id == null || amount <= 0) {
            return get(player, aspect);
        }
        int total = (int) Math.min(Integer.MAX_VALUE, (long) pointsOf(player).get(id) + amount);
        setAndSend(player, Map.of(id, total));
        return total;
    }

    public static void add(ServerPlayer player, AspectList points) {
        ResearchPoints current = pointsOf(player);
        Map<ResourceLocation, Integer> changed = new LinkedHashMap<>();
        whole(points).forEach((aspect, amount) -> {
            ResourceLocation id = aspect.id();
            if (id != null) {
                changed.put(id, (int) Math.min(Integer.MAX_VALUE, (long) current.get(id) + amount));
            }
        });
        setAndSend(player, changed);
    }

    private static Map<Aspect, Integer> whole(AspectList list) {
        Map<Aspect, Integer> amounts = new LinkedHashMap<>();
        for (AspectStack stack : list) {
            float amount = stack.getAmount();
            if (amount != Math.floor(amount)) {
                throw new IllegalArgumentException("Research points must be whole, not " + amount + " " +
                        stack.getAspect().id());
            }
            amounts.put(stack.getAspect(), (int) Math.min(Integer.MAX_VALUE, amount));
        }
        return amounts;
    }

    public static int remove(ServerPlayer player, Aspect aspect, int amount) {
        ResourceLocation id = aspect.id();
        if (id == null || amount <= 0) {
            return 0;
        }
        int had = pointsOf(player).get(id);
        int taken = Math.min(had, amount);
        if (taken > 0) {
            setAndSend(player, Map.of(id, had - taken));
        }
        return taken;
    }

    public static void set(ServerPlayer player, Aspect aspect, int amount) {
        ResourceLocation id = aspect.id();
        if (id != null) {
            setAndSend(player, Map.of(id, Math.max(0, amount)));
        }
    }

    public static boolean canAfford(Map<ResourceLocation, Integer> points, AspectList cost) {
        return canAfford(points, whole(cost));
    }

    private static boolean canAfford(Map<ResourceLocation, Integer> points, Map<Aspect, Integer> cost) {
        for (Map.Entry<Aspect, Integer> entry : cost.entrySet()) {
            ResourceLocation id = entry.getKey().id();
            if (entry.getValue() > 0 && (id == null || points.getOrDefault(id, 0) < entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    public static boolean spend(ServerPlayer player, AspectList list) {
        Map<Aspect, Integer> cost = whole(list);
        ResearchPoints current = pointsOf(player);
        if (!canAfford(current.all(), cost)) {
            return false;
        }
        Map<ResourceLocation, Integer> changed = new LinkedHashMap<>();
        cost.forEach((aspect, amount) -> {
            if (amount > 0) {
                changed.put(aspect.id(), current.get(aspect.id()) - amount);
            }
        });
        setAndSend(player, changed);
        return true;
    }

    public static CombineResult combine(ServerPlayer player, Aspect first, Aspect second, int count) {
        if (count < 1) {
            return CombineResult.INVALID_COUNT;
        }
        if (!(ArcanaAPI.get().aspect().getCompoundFromParts(first, second) instanceof CombinationAspect combined) ||
                combined.id() == null) {
            return CombineResult.NO_COMBINATION;
        }
        Map<Aspect, Integer> cost = new LinkedHashMap<>();
        cost.merge(first, count, Integer::sum);
        cost.merge(second, count, Integer::sum);
        ResearchPoints current = pointsOf(player);
        if (!canAfford(current.all(), cost)) {
            return CombineResult.CANNOT_AFFORD;
        }
        Map<ResourceLocation, Integer> changed = new LinkedHashMap<>();
        cost.forEach((aspect, amount) -> changed.put(aspect.id(), current.get(aspect.id()) - amount));
        changed.merge(combined.id(), (int) Math.min(Integer.MAX_VALUE, (long) current.get(combined.id()) + count),
                (spent, total) -> total);
        setAndSend(player, changed);
        return CombineResult.COMBINED;
    }

    public static boolean giveStartingPoints(ServerPlayer player) {
        ResearchPoints current = pointsOf(player);
        if (current.startingPointsGiven()) {
            return false;
        }
        current.setStartingPointsGiven();
        List<AspectStack> primals = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (aspect instanceof PrimalAspect) {
                primals.add(new AspectStack(aspect, ResearchPointsAPI.STARTING_PRIMAL_POINTS));
            }
        }
        add(player, AspectList.of(primals));
        KnowledgeSavedData.get(player.server).setDirty();
        return true;
    }

    public static int reset(ServerPlayer player) {
        int removed = pointsOf(player).clear();
        if (removed > 0) {
            KnowledgeSavedData.get(player.server).setDirty();
            sync(player);
        }
        return removed;
    }

    public static void sync(ServerPlayer player) {
        send(player, Map.copyOf(points(player)), true);
    }

    private static ResearchPoints pointsOf(ServerPlayer player) {
        return KnowledgeSavedData.get(player.server).points(player.getUUID());
    }

    private static void setAndSend(ServerPlayer player, Map<ResourceLocation, Integer> changed) {
        if (changed.isEmpty()) {
            return;
        }
        ResearchPoints current = pointsOf(player);
        changed.forEach(current::set);
        KnowledgeSavedData.get(player.server).setDirty();
        send(player, changed, false);
    }

    private static void send(ServerPlayer player, Map<ResourceLocation, Integer> points, boolean replace) {
        if (canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new ResearchPointsPacket(points, replace));
        }
    }

    private static boolean canReceivePackets(@Nullable ServerPlayer player) {
        return player != null && !(player instanceof FakePlayer) && player.connection != null &&
                player.connection.connection.channel() != null;
    }
}
