package io.pengudev.arcana.common.research;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;

import java.nio.charset.StandardCharsets;
import java.util.Collection;

/**
 * A checksum of a set of knowledge ids, sent with each knowledge change so a client can tell whether
 * its copy still matches the server's.
 *
 * <p>
 * It is the number of ids and the sum of a 64-bit hash of each, so it doesn't depend on the order
 * of the ids, and adding or removing one id updates it in constant time. The hash is the same on
 * every machine and Java version.
 *
 * @param size how many ids the set has
 * @param hash the sum of the ids' hashes, wrapping around on overflow
 */
public record KnowledgeChecksum(int size, long hash) {

    public static final KnowledgeChecksum EMPTY = new KnowledgeChecksum(0, 0);

    private static final HashFunction HASH = Hashing.murmur3_128();

    /** Returns the checksum of a set of ids. Repeated ids must already have been removed. */
    public static KnowledgeChecksum of(Collection<ResourceLocation> ids) {
        long hash = 0;
        for (ResourceLocation id : ids) {
            hash += hash(id);
        }
        return new KnowledgeChecksum(ids.size(), hash);
    }

    /** Returns the checksum with an id added. Only call it for an id that isn't in the set yet. */
    public KnowledgeChecksum plus(ResourceLocation id) {
        return new KnowledgeChecksum(size + 1, hash + hash(id));
    }

    /** Returns the checksum with an id removed. Only call it for an id that is in the set. */
    public KnowledgeChecksum minus(ResourceLocation id) {
        return new KnowledgeChecksum(size - 1, hash - hash(id));
    }

    private static long hash(ResourceLocation id) {
        return HASH.hashString(id.toString(), StandardCharsets.UTF_8).asLong();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(size);
        buf.writeLong(hash);
    }

    public static KnowledgeChecksum read(FriendlyByteBuf buf) {
        return new KnowledgeChecksum(buf.readVarInt(), buf.readLong());
    }
}
