package io.pengudev.arcana.common.research;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class KnowledgeChecksumTest {

    private static final ResourceLocation A = ResourceLocation.fromNamespaceAndPath("arcana", "a");
    private static final ResourceLocation B = ResourceLocation.fromNamespaceAndPath("arcana", "b");
    private static final ResourceLocation C = ResourceLocation.fromNamespaceAndPath("addon", "c");

    @Test
    void orderDoesNotMatter() {
        assertEquals(KnowledgeChecksum.of(List.of(A, B, C)), KnowledgeChecksum.of(List.of(C, A, B)));
    }

    @Test
    void incrementalMatchesFull() {
        KnowledgeChecksum built = KnowledgeChecksum.EMPTY.plus(A).plus(B).plus(C).minus(B);
        assertEquals(KnowledgeChecksum.of(List.of(A, C)), built);
        assertEquals(KnowledgeChecksum.EMPTY, built.minus(A).minus(C));
    }

    @Test
    void differentSetsDiffer() {
        assertNotEquals(KnowledgeChecksum.of(List.of(A, B)), KnowledgeChecksum.of(List.of(A, C)));
        assertNotEquals(KnowledgeChecksum.of(List.of(A)), KnowledgeChecksum.of(List.of(A, B)));
    }

    @Test
    void playerKnowledgeTracksChecksum() {
        PlayerKnowledge knowledge = new PlayerKnowledge();
        knowledge.add(A);
        knowledge.add(B);
        knowledge.add(A); // already there: must not count twice
        knowledge.remove(C); // never there: must not be subtracted
        assertEquals(KnowledgeChecksum.of(List.of(A, B)), knowledge.checksum());
        knowledge.remove(A);
        assertEquals(KnowledgeChecksum.of(List.of(B)), knowledge.checksum());
        knowledge.clear();
        assertEquals(KnowledgeChecksum.EMPTY, knowledge.checksum());
    }
}
