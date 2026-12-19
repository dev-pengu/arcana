package io.pengudev.arcana.server.research;

import io.pengudev.arcana.Persistable;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.TriggerProgressPacket;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.common.research.trigger.TriggerProgress;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import io.netty.buffer.Unpooled;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Keeps players' progress toward knowledge triggers, the same way for every trigger type: each type's
 * {@link TriggerProgress} says what its progress is, and this saves it, sends it to the player,
 * unlocks automatic knowledge when it changes, and shows the study toast when a change meets a
 * trigger.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TriggerManager {

    /** The player's saved progress for a trigger type that saves any. */
    public static <S extends Persistable> S state(ServerPlayer player, TriggerProgress<S> progress) {
        return Objects.requireNonNull(KnowledgeSavedData.get(player.server).triggers(player.getUUID(), progress),
                () -> progress.type() + " saves no progress");
    }

    /** The knowledge the player hasn't unlocked whose trigger they haven't met yet. */
    public static List<Knowledge> waiting(ServerPlayer player) {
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

    /** Makes a change to the player's progress, then saves it and reacts as {@link #changed} does. */
    public static void change(ServerPlayer player, TriggerProgress<?> progress, Runnable change) {
        List<Knowledge> waiting = waiting(player);
        change.run();
        KnowledgeSavedData.get(player.server).setDirty();
        changed(player, progress, waiting);
    }

    /**
     * Reacts to the player's progress having changed: sends it to them, unlocks automatic knowledge,
     * and shows the study toast if any of the knowledge that was waiting on its trigger isn't now.
     *
     * @param waitingBefore what {@link #waiting} was before the change
     */
    public static void changed(ServerPlayer player, TriggerProgress<?> progress, List<Knowledge> waitingBefore) {
        sync(player, progress, metAny(player, waitingBefore));
        KnowledgeManager.unlockAutomatic(player);
    }

    /** Unlocks automatic knowledge, returning whether any of the waiting knowledge's triggers are now met. */
    public static boolean unlockAfterChange(ServerPlayer player, List<Knowledge> waitingBefore) {
        boolean met = metAny(player, waitingBefore);
        KnowledgeManager.unlockAutomatic(player);
        return met;
    }

    private static boolean metAny(ServerPlayer player, List<Knowledge> waitingBefore) {
        return waitingBefore.stream().anyMatch(knowledge -> KnowledgeManager.isTriggerMet(player, knowledge));
    }

    /** Sends the player all their progress, for every trigger type. */
    public static void sync(ServerPlayer player) {
        for (TriggerProgress<?> progress : KnowledgeTriggers.progress()) {
            sync(player, progress, false);
        }
    }

    /** Sends the player all their progress for one trigger type. */
    public static void sync(ServerPlayer player, TriggerProgress<?> progress, boolean study) {
        if (!KnowledgeManager.canReceivePackets(player)) {
            return;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        progress.write(player, buf);
        byte[] payload = new byte[buf.readableBytes()];
        buf.readBytes(payload);
        NetworkService.sendToPlayer(player, new TriggerProgressPacket(progress.type(), payload, study));
    }

    /** Forgets all the player's progress that can be forgotten, returning how many things that was. */
    public static int reset(ServerPlayer player) {
        int forgotten = 0;
        for (TriggerProgress<?> progress : KnowledgeTriggers.progress()) {
            int count = progress.reset(player);
            if (count > 0) {
                forgotten += count;
                KnowledgeSavedData.get(player.server).setDirty();
                sync(player, progress, false);
            }
        }
        return forgotten;
    }
}
