package io.pengudev.arcana.server.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.DiscoveredAspectsPacket;
import io.pengudev.arcana.common.network.packet.ResearchPointsPacket;
import io.pengudev.arcana.common.research.ResearchPoints;
import io.pengudev.arcana.event.AspectDiscoveredEvent;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.module.ResearchPointsAPI.CombineResult;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Changes and reads players' research points on the server. Every change is saved with the world
 * and sent to the player: all their points when they log in or are reset, and after that only the
 * aspects that changed. See {@link ResearchPointsPacket}.
 *
 * <p>
 * Also keeps which aspects each player has discovered: the primals from the start, and any other
 * the first time they gain points in it, once they know both its parts; points in an aspect they
 * can't discover yet are kept, and discover it when they learn its parts. See
 * {@link DiscoveredAspectsPacket}.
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

    public static int addToDiscovered(ServerPlayer player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        ResearchPoints current = pointsOf(player);
        Map<ResourceLocation, Integer> changed = new LinkedHashMap<>();
        for (Aspect aspect : discovered(player)) {
            changed.put(aspect.id(), (int) Math.min(Integer.MAX_VALUE, (long) current.get(aspect.id()) + amount));
        }
        setAndSend(player, changed);
        return changed.size();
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
        sendDiscovered(player, pointsOf(player).discovered(), true, false);
    }

    // -----------------------------------------------------------------
    // Discovery
    // -----------------------------------------------------------------

    public static boolean isDiscovered(ServerPlayer player, Aspect aspect) {
        return isDiscovered(pointsOf(player), aspect);
    }

    public static boolean isDiscovered(ResearchPoints points, Aspect aspect) {
        return aspect instanceof PrimalAspect || aspect.id() != null && points.hasDiscovered(aspect.id());
    }

    public static boolean canDiscover(ServerPlayer player, Aspect aspect) {
        return canDiscover(pointsOf(player), aspect);
    }

    public static boolean canDiscover(ResearchPoints points, Aspect aspect) {
        return isDiscovered(points, aspect) || aspect instanceof CombinationAspect combination &&
                isDiscovered(points, combination.parts().left().get()) &&
                isDiscovered(points, combination.parts().right().get());
    }

    public static boolean discover(ServerPlayer player, Aspect aspect) {
        return discoverAll(player, List.of(aspect)).contains(aspect);
    }

    private static List<Aspect> discoverAll(ServerPlayer player, Collection<Aspect> aspects) {
        ResearchPoints current = pointsOf(player);
        List<Aspect> found = new ArrayList<>();
        for (Aspect aspect : aspects) {
            if (discoverOne(current, aspect)) {
                found.add(aspect);
            }
        }
        boolean more = !found.isEmpty();
        while (more) {
            more = false;
            for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
                if (aspect.id() != null && current.get(aspect.id()) > 0 && discoverOne(current, aspect)) {
                    found.add(aspect);
                    more = true;
                }
            }
        }
        finishDiscovering(player, found, true);
        return found;
    }

    public static List<Aspect> discoverEverything(ServerPlayer player) {
        ResearchPoints current = pointsOf(player);
        List<Aspect> found = new ArrayList<>();
        boolean more = true;
        while (more) {
            more = false;
            for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
                if (discoverOne(current, aspect)) {
                    found.add(aspect);
                    more = true;
                }
            }
        }
        finishDiscovering(player, found, false);
        return found;
    }

    private static void finishDiscovering(ServerPlayer player, List<Aspect> found, boolean announce) {
        if (found.isEmpty()) {
            return;
        }
        KnowledgeSavedData.get(player.server).setDirty();
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        found.forEach(aspect -> ids.add(aspect.id()));
        sendDiscovered(player, ids, false, announce);
        found.forEach(aspect -> MinecraftForge.EVENT_BUS.post(new AspectDiscoveredEvent(player, aspect)));
    }

    private static boolean discoverOne(ResearchPoints current, Aspect aspect) {
        return aspect.id() != null && !isDiscovered(current, aspect) && canDiscover(current, aspect) &&
                current.discover(aspect.id());
    }

    public static boolean forget(ServerPlayer player, Aspect aspect) {
        if (aspect.id() == null || !pointsOf(player).forget(aspect.id())) {
            return false;
        }
        KnowledgeSavedData.get(player.server).setDirty();
        sendDiscovered(player, pointsOf(player).discovered(), true, false);
        return true;
    }

    public static int forgetAll(ServerPlayer player) {
        int forgotten = pointsOf(player).forgetAll();
        if (forgotten > 0) {
            KnowledgeSavedData.get(player.server).setDirty();
            sendDiscovered(player, Set.of(), true, false);
        }
        return forgotten;
    }

    public static List<Aspect> discovered(ServerPlayer player) {
        ResearchPoints current = pointsOf(player);
        List<Aspect> all = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (isDiscovered(current, aspect)) {
                all.add(aspect);
            }
        }
        return all;
    }

    private static void sendDiscovered(ServerPlayer player, Set<ResourceLocation> ids, boolean replace,
                                       boolean announce) {
        if (canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new DiscoveredAspectsPacket(Set.copyOf(ids), replace, announce));
        }
    }

    private static ResearchPoints pointsOf(ServerPlayer player) {
        return KnowledgeSavedData.get(player.server).points(player.getUUID());
    }

    private static void setAndSend(ServerPlayer player, Map<ResourceLocation, Integer> changed) {
        if (changed.isEmpty()) {
            return;
        }
        ResearchPoints current = pointsOf(player);
        List<Aspect> gained = new ArrayList<>();
        changed.forEach((id, amount) -> {
            Aspect aspect = ArcanaAPI.get().aspect().get(id);
            if (aspect != null && amount > current.get(id)) {
                gained.add(aspect);
            }
        });
        changed.forEach(current::set);
        KnowledgeSavedData.get(player.server).setDirty();
        send(player, changed, false);
        discoverAll(player, gained);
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
