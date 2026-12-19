package io.pengudev.arcana.client.research;

import io.pengudev.arcana.client.research.ClientKnowledge;
import io.pengudev.arcana.client.research.ClientKnowledge.DeltaResult;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Action;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Delta;
import io.pengudev.arcana.common.research.KnowledgeChecksum;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientKnowledgeTest {

    private static final ResourceLocation A = ResourceLocation.fromNamespaceAndPath("arcana", "a");
    private static final ResourceLocation B = ResourceLocation.fromNamespaceAndPath("arcana", "b");
    private static final ResourceLocation C = ResourceLocation.fromNamespaceAndPath("arcana", "c");

    @BeforeEach
    void reset() {
        ClientKnowledge.set(Set.of(A));
    }

    @Test
    void matchingDeltaIsApplied() {
        List<Delta> changeSet = List.of(
                new Delta(B, Action.ADDED),
                new Delta(C, Action.ADDED),
                new Delta(A, Action.REMOVED));
        DeltaResult result = ClientKnowledge.applyDelta(changeSet,
                KnowledgeChecksum.of(List.of(B, C)), 0);
        assertEquals(DeltaResult.MATCHED, result);
        assertEquals(Set.of(B, C), ClientKnowledge.unlocked());
    }

    @Test
    void driftAsksForSyncOnceThenWaits() {
        // The server says it has A, B and C, but the client only ever saw A: a delta was missed.
        KnowledgeChecksum serverAfterB = KnowledgeChecksum.of(List.of(A, B, C));
        assertEquals(DeltaResult.REQUEST_SYNC,
                ClientKnowledge.applyDelta(List.of(new Delta(B, Action.ADDED)), serverAfterB, 0));
        assertEquals(DeltaResult.SYNC_PENDING, ClientKnowledge.applyDelta(List.of(), serverAfterB, 1_000));
        // Still no full sync after the retry time: ask again.
        assertEquals(DeltaResult.REQUEST_SYNC, ClientKnowledge.applyDelta(List.of(), serverAfterB,
                ClientKnowledge.RESYNC_RETRY_MILLIS));
    }

    @Test
    void fullSyncFixesDrift() {
        KnowledgeChecksum server = KnowledgeChecksum.of(List.of(A, B, C));
        ClientKnowledge.applyDelta(List.of(new Delta(B, Action.ADDED)), server, 0);
        ClientKnowledge.set(Set.of(A, B, C));
        assertEquals(DeltaResult.MATCHED, ClientKnowledge.applyDelta(List.of(new Delta(C, Action.REMOVED)),
                KnowledgeChecksum.of(List.of(A, B)), 100));
        assertEquals(Set.of(A, B), ClientKnowledge.unlocked());
    }
}
