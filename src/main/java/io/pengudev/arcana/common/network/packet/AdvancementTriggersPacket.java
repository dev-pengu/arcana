package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/**
 * Sends a player which of the advancements named by knowledge triggers they have earned, all of
 * them each time, replacing what the client had. Sent on login, after {@code /reload}, and when
 * one of those advancements is earned or taken away.
 *
 * @param done the advancements earned
 */
public record AdvancementTriggersPacket(Set<ResourceLocation> done) implements NetPacket {

    public static AdvancementTriggersPacket decode(FriendlyByteBuf buf) {
        return new AdvancementTriggersPacket(buf.readCollection(HashSet::new, FriendlyByteBuf::readResourceLocation));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(done, FriendlyByteBuf::writeResourceLocation);
    }
}
