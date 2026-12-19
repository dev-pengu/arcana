package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Sends a player the aspects they have discovered, besides the primals. On login or a reset,
 * {@code replace} is set and they are all of them; after a discovery they are only the new ones,
 * and {@code announce} shows them in a toast.
 *
 * @param aspects  aspect ids
 * @param replace  whether these are all of them, replacing what the client had
 * @param announce whether to show the player a toast for them
 */
public record DiscoveredAspectsPacket(Set<ResourceLocation> aspects, boolean replace, boolean announce)
        implements NetPacket {

    public static DiscoveredAspectsPacket decode(FriendlyByteBuf buf) {
        boolean replace = buf.readBoolean();
        boolean announce = buf.readBoolean();
        return new DiscoveredAspectsPacket(buf.readCollection(LinkedHashSet::new,
                FriendlyByteBuf::readResourceLocation), replace, announce);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(replace);
        buf.writeBoolean(announce);
        buf.writeCollection(aspects, FriendlyByteBuf::writeResourceLocation);
    }
}
