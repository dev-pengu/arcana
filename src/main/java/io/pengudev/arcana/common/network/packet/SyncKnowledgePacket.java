package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.research.PlayerKnowledge;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/**
 * Sends a player the ids of all the knowledge they have unlocked, replacing what their client had.
 * Sent when they log in, when their knowledge is reset, and when their client asks for it with a
 * {@link RequestKnowledgeSyncPacket}. Other changes send a {@link KnowledgeDeltaPacket}.
 */
public record SyncKnowledgePacket(Set<ResourceLocation> unlocked) implements NetPacket {

    public static SyncKnowledgePacket decode(FriendlyByteBuf buf) {
        return new SyncKnowledgePacket(PlayerKnowledge.read(buf));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        PlayerKnowledge.write(buf, unlocked);
    }
}
