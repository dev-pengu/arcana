package io.pengudev.arcana.server.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.aspect.WholeAspects;
import io.pengudev.arcana.common.aspect.entity.EntityAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ScanLackingPacket;
import io.pengudev.arcana.common.network.packet.ScanToastPacket;
import io.pengudev.arcana.common.network.packet.ScansPacket;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.event.ScanEvent;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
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
 * and sent to the player. A first scan gives the target's aspects as research points and checks
 * knowledge triggers, and the player is shown toasts: the points they gained, and that they should
 * go study if the scan met a trigger.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanManager {

    public static Set<ScanTarget> scans(ServerPlayer player) {
        return scansOf(player).all();
    }

    public static AspectList pointsFor(ScanTarget target) {
        AspectList aspects = switch (target.type()) {
            case ITEM -> BuiltInRegistries.ITEM.getOptional(target.id())
                    .map(item -> ItemAspects.get(new ItemStack(item))).orElse(AspectList.EMPTY);
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE.getOptional(target.id())
                    .map(EntityAspects::get).orElse(AspectList.EMPTY);
            case PLAYER -> AspectList.of(new AspectStack(ArcanaAspects.HUMAN, ScanAPI.PLAYER_HUMAN_POINTS));
            case BLOCK -> AspectList.EMPTY;
        };
        return WholeAspects.ceil(aspects);
    }

    public static ScanResult scan(ServerPlayer player, ScanTarget target) {
        if (player.getUUID().equals(target.playerId())) {
            return new ScanResult(Outcome.NOT_SCANNABLE, AspectList.EMPTY);
        }
        PlayerScans scans = scansOf(player);
        if (scans.has(target)) {
            return new ScanResult(Outcome.ALREADY_SCANNED, AspectList.EMPTY);
        }
        AspectList points = pointsFor(target);
        if (target.type() == ScanTarget.Type.PLAYER) {
            points = points.add(randomPlayerAspects(player.getRandom(),
                    aspect -> ResearchPointsManager.canDiscover(player, aspect)));
        }
        for (AspectStack stack : points) {
            if (!ResearchPointsManager.canDiscover(player, stack.getAspect())) {
                if (KnowledgeManager.canReceivePackets(player)) {
                    NetworkService.sendToPlayer(player, new ScanLackingPacket(target));
                }
                return new ScanResult(Outcome.LACKING_KNOWLEDGE, AspectList.EMPTY);
            }
        }
        if (MinecraftForge.EVENT_BUS.post(new ScanEvent.Scan(player, target))) {
            return new ScanResult(Outcome.CANCELLED, AspectList.EMPTY);
        }
        List<Knowledge> waiting = untriggered(player);
        scans.add(target);
        KnowledgeSavedData.get(player.server).setDirty();
        if (KnowledgeManager.canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new ScansPacket(Set.of(target), false));
        }
        if (!points.isEmpty()) {
            ResearchPointsManager.add(player, points);
        }
        MinecraftForge.EVENT_BUS.post(new ScanEvent.Scanned(player, target, points));
        KnowledgeManager.unlockAutomatic(player);
        boolean study = waiting.stream().anyMatch(knowledge -> KnowledgeManager.isTriggerMet(player, knowledge));
        if ((study || !points.isEmpty()) && KnowledgeManager.canReceivePackets(player)) {
            Map<ResourceLocation, Integer> gained = new LinkedHashMap<>();
            for (AspectStack stack : points) {
                gained.merge(stack.getAspect().id(), (int) stack.getAmount(), Integer::sum);
            }
            NetworkService.sendToPlayer(player, new ScanToastPacket(gained, study));
        }
        return new ScanResult(Outcome.SCANNED, points);
    }

    private static List<Knowledge> untriggered(ServerPlayer player) {
        List<Knowledge> waiting = new ArrayList<>();
        Set<ResourceLocation> unlocked = KnowledgeManager.unlockedIds(player);
        for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
            if (knowledge.triggered() && !unlocked.contains(knowledge.id()) &&
                    !KnowledgeManager.isTriggerMet(player, knowledge)) {
                waiting.add(knowledge);
            }
        }
        return waiting;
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
