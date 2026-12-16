package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.research.KnowledgeChecksum;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells a player which knowledge they just gained or lost, for their client to apply to the set it
 * already has. Sent whenever their knowledge changes, except on a reset, which sends a
 * {@link SyncKnowledgePacket}.
 *
 * <p>
 * If the client's set doesn't match {@code checksum} afterwards, its copy has drifted from the
 * server's, and it asks for a full sync with a {@link RequestKnowledgeSyncPacket}.
 *
 * @param deltas   the list of delta change events
 * @param checksum the checksum of the player's full set after the change
 */
public record KnowledgeDeltaPacket(List<Delta> deltas, KnowledgeChecksum checksum) implements NetPacket {

    public static KnowledgeDeltaPacket decode(FriendlyByteBuf buf) {
        List<Delta> deltas = buf.readCollection(ArrayList::new, Delta::decode);
        return new KnowledgeDeltaPacket(deltas, KnowledgeChecksum.read(buf));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(deltas, Delta::encode);
        checksum.write(buf);
    }

    public record Delta(ResourceLocation id, Action action) {

        public static Delta decode(FriendlyByteBuf buf) {
            return new Delta(buf.readResourceLocation(), buf.readEnum(Action.class));
        }

        public static FriendlyByteBuf encode(FriendlyByteBuf buf, Delta delta) {
            buf.writeResourceLocation(delta.id);
            buf.writeEnum(delta.action);
            return buf;
        }
    }

    public enum Action {
        ADDED,
        REMOVED
    }
}
