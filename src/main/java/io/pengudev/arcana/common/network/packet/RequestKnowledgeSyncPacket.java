package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent by a client whose knowledge no longer matches the checksum of a {@link KnowledgeDeltaPacket},
 * asking the server to send all of it again.
 */
public record RequestKnowledgeSyncPacket() implements ServerboundPacket {

    public static RequestKnowledgeSyncPacket decode(FriendlyByteBuf buf) {
        return new RequestKnowledgeSyncPacket();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {}

    @Override
    public void handle(ServerPlayer sender) {
        KnowledgeManager.handleSyncRequest(sender);
    }
}
