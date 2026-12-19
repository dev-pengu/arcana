package io.pengudev.arcana.client.research;

import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Action;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Delta;
import io.pengudev.arcana.common.research.KnowledgeChecksum;
import io.pengudev.arcana.common.research.PlayerKnowledge;

import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Set;

/**
 * The knowledge the local player has unlocked, kept up to date from the server's full syncs and
 * deltas. Uses no client-only classes, so common code can read it.
 *
 * <p>
 * Changed only on the client's main thread. Readers get a snapshot that is replaced, never changed,
 * so they can read it from any thread.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientKnowledge {

    /** How long to wait for a full sync before asking again, if deltas still don't match. */
    static final long RESYNC_RETRY_MILLIS = 5_000;

    private static final PlayerKnowledge knowledge = new PlayerKnowledge();
    private static volatile Set<ResourceLocation> snapshot = Set.of();
    /** When a full sync was last asked for, or {@code -1} if none is pending. */
    private static long resyncRequestedAt = -1;

    /** What the packet handler should do after applying a delta. */
    public enum DeltaResult {
        MATCHED,
        REQUEST_SYNC,
        SYNC_PENDING
    }

    /** Returns the ids of the knowledge the local player has unlocked. */
    public static Set<ResourceLocation> unlocked() {
        return snapshot;
    }

    /** Replaces the whole set, from a full sync. */
    public static void set(Set<ResourceLocation> ids) {
        knowledge.set(ids);
        resyncRequestedAt = -1;
        publish();
    }

    /** Applies a delta from the server and checks the result against the server's checksum. */
    public static DeltaResult applyDelta(List<Delta> deltas, KnowledgeChecksum checksum) {
        return applyDelta(deltas, checksum, Util.getMillis());
    }

    static DeltaResult applyDelta(List<Delta> deltas, KnowledgeChecksum checksum, long now) {
        deltas.forEach(delta -> {
            if (delta.action() == Action.ADDED)
                knowledge.add(delta.id());
            if (delta.action() == Action.REMOVED)
                knowledge.remove(delta.id());
        });
        publish();

        if (knowledge.checksum().equals(checksum)) {
            return DeltaResult.MATCHED;
        }
        if (resyncRequestedAt >= 0 && now - resyncRequestedAt < RESYNC_RETRY_MILLIS) {
            return DeltaResult.SYNC_PENDING;
        }
        resyncRequestedAt = now;
        return DeltaResult.REQUEST_SYNC;
    }

    private static void publish() {
        snapshot = Set.copyOf(knowledge.ids());
    }
}
