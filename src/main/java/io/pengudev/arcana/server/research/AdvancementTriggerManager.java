package io.pengudev.arcana.server.research;

import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.AdvancementTriggersPacket;
import io.pengudev.arcana.common.network.packet.ScanToastPacket;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.trigger.AdvancementTrigger;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Keeps {@link AdvancementTrigger}s working: tells each player's client which of the advancements
 * they name the player has earned, and, when one is earned, unlocks automatic knowledge and shows
 * the study toast if it met a trigger, as a scan does.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdvancementTriggerManager {

    public static void sync(ServerPlayer player) {
        if (!KnowledgeManager.canReceivePackets(player)) {
            return;
        }
        Set<ResourceLocation> done = new HashSet<>();
        for (ResourceLocation advancement : named()) {
            if (AdvancementTrigger.isDone(player, advancement)) {
                done.add(advancement);
            }
        }
        NetworkService.sendToPlayer(player, new AdvancementTriggersPacket(done));
    }

    public static void earned(ServerPlayer player, ResourceLocation advancement) {
        if (!named().contains(advancement)) {
            return;
        }
        boolean study = false;
        Set<ResourceLocation> unlocked = KnowledgeManager.unlockedIds(player);
        for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
            if (knowledge.triggered() && !unlocked.contains(knowledge.id()) &&
                    knowledge.trigger().isMet(player) &&
                    !KnowledgeTriggers.isMetWithout(knowledge.trigger(), player, advancement)) {
                study = true;
                break;
            }
        }
        sync(player);
        KnowledgeManager.unlockAutomatic(player);
        if (study && KnowledgeManager.canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new ScanToastPacket(Map.of(), true));
        }
    }

    public static void revoked(ServerPlayer player, ResourceLocation advancement) {
        if (named().contains(advancement)) {
            sync(player);
        }
    }

    private static Set<ResourceLocation> named() {
        return KnowledgeTriggers.advancements(ResearchData.server().knowledge().values());
    }
}
