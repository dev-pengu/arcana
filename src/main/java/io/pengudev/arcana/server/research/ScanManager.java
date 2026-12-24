package io.pengudev.arcana.server.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.aspect.TargetAspects;
import io.pengudev.arcana.common.aspect.WholeAspects;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ScanLackingPacket;
import io.pengudev.arcana.common.network.packet.ScanToastPacket;
import io.pengudev.arcana.common.network.packet.ScansPacket;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.event.ScanEvent;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.common.MinecraftForge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Records and reads what players have scanned, on the server. Every change is saved with the world
 * and sent to the player. Several targets can be scanned together, as an item stack is scanned with
 * its parts. A first scan gives the target's aspects as research points and checks
 * knowledge triggers, and the player is shown toasts: the points they gained, and that they should
 * go study if the scan met a trigger.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanManager {

    public static Set<ScanTarget> scans(ServerPlayer player) {
        return scansOf(player).all();
    }

    public static AspectList pointsFor(ScanTarget target) {
        return WholeAspects.ceil(TargetAspects.of(target));
    }

    public static ScanResult scan(ServerPlayer player, ScanTarget target) {
        return scan(player, List.of(target));
    }

    /**
     * Scans several targets together, as scanning an item stack scans its item and parts. See
     * {@link io.pengudev.arcana.module.ScanAPI#scan(ServerPlayer, List)}.
     */
    public static ScanResult scan(ServerPlayer player, List<ScanTarget> targets) {
        return scan(player, targets, Map.of());
    }

    /**
     * Scans several targets together, as {@link #scan(ServerPlayer, List)} does, but with the points of some
     * targets given rather than read from aspect data: an aura node's come from the node.
     */
    public static ScanResult scan(ServerPlayer player, List<ScanTarget> targets, Map<ScanTarget, AspectList> known) {
        PlayerScans scans = scansOf(player);
        boolean self = false;
        Map<ScanTarget, AspectList> fresh = new LinkedHashMap<>();
        for (ScanTarget target : targets) {
            if (player.getUUID().equals(target.playerId())) {
                self = true;
            } else if (!scans.has(target) && !fresh.containsKey(target)) {
                AspectList points = known.containsKey(target) ? known.get(target) : pointsFor(target);
                if (target.type() == ScanTarget.Type.PLAYER) {
                    points = points.add(randomPlayerAspects(player.getRandom(),
                            aspect -> ResearchPointsManager.canDiscover(player, aspect)));
                }
                fresh.put(target, points);
            }
        }
        if (fresh.isEmpty()) {
            return new ScanResult(self && targets.size() == 1 ? Outcome.NOT_SCANNABLE : Outcome.ALREADY_SCANNED,
                    AspectList.EMPTY);
        }
        for (AspectList points : fresh.values()) {
            for (AspectStack stack : points) {
                if (!ResearchPointsManager.canDiscover(player, stack.getAspect())) {
                    if (KnowledgeManager.canReceivePackets(player)) {
                        NetworkService.sendToPlayer(player, new ScanLackingPacket(List.copyOf(targets)));
                    }
                    return new ScanResult(Outcome.LACKING_KNOWLEDGE, AspectList.EMPTY);
                }
            }
        }
        fresh.keySet().removeIf(target -> MinecraftForge.EVENT_BUS.post(new ScanEvent.Scan(player, target)));
        if (fresh.isEmpty()) {
            return new ScanResult(Outcome.CANCELLED, AspectList.EMPTY);
        }

        List<Knowledge> waiting = TriggerManager.waiting(player);
        fresh.keySet().forEach(scans::add);
        KnowledgeSavedData.get(player.server).setDirty();
        if (KnowledgeManager.canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new ScansPacket(Set.copyOf(fresh.keySet()), false));
        }
        AspectList total = AspectList.EMPTY;
        for (AspectList points : fresh.values()) {
            total = total.add(points);
        }
        if (!total.isEmpty()) {
            ResearchPointsManager.add(player, total);
        }
        fresh.forEach((target, points) -> MinecraftForge.EVENT_BUS.post(new ScanEvent.Scanned(player, target, points)));
        boolean study = TriggerManager.unlockAfterChange(player, waiting);
        if ((study || !total.isEmpty()) && KnowledgeManager.canReceivePackets(player)) {
            Map<ResourceLocation, Integer> gained = new LinkedHashMap<>();
            for (AspectStack stack : total) {
                gained.merge(stack.getAspect().id(), (int) stack.getAmount(), Integer::sum);
            }
            NetworkService.sendToPlayer(player, new ScanToastPacket(gained, study));
        }
        return new ScanResult(Outcome.SCANNED, total);
    }

    public static AspectList randomPlayerAspects(RandomSource random) {
        return randomPlayerAspects(random, aspect -> true);
    }

    public static AspectList randomPlayerAspects(RandomSource random, Predicate<Aspect> allowed) {
        List<Aspect> candidates = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (aspect != ArcanaAspects.HUMAN && !(aspect instanceof PrimalAspect) && allowed.test(aspect)) {
                candidates.add(aspect);
            }
        }
        List<AspectStack> picked = new ArrayList<>();
        for (int i = 0; i < ScanAPI.PLAYER_RANDOM_ASPECTS && !candidates.isEmpty(); i++) {
            Aspect aspect = candidates.remove(random.nextInt(candidates.size()));
            picked.add(new AspectStack(aspect,
                    Mth.randomBetweenInclusive(random, ScanAPI.PLAYER_RANDOM_MIN, ScanAPI.PLAYER_RANDOM_MAX)));
        }
        return AspectList.of(picked);
    }

    public static boolean forget(ServerPlayer player, ScanTarget target) {
        if (!scansOf(player).remove(target)) {
            return false;
        }
        KnowledgeSavedData.get(player.server).setDirty();
        sync(player);
        return true;
    }

    public static int forgetAll(ServerPlayer player) {
        int removed = scansOf(player).clear();
        if (removed > 0) {
            KnowledgeSavedData.get(player.server).setDirty();
            sync(player);
        }
        return removed;
    }

    public static void sync(ServerPlayer player) {
        if (KnowledgeManager.canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new ScansPacket(Set.copyOf(scans(player)), true));
        }
    }

    private static PlayerScans scansOf(ServerPlayer player) {
        return KnowledgeSavedData.get(player.server).scans(player.getUUID());
    }
}
