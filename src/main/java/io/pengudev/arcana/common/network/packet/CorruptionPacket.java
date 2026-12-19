package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.corruption.PlayerCorruption;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Sends a player all their corruption, after it changes and when they log in. It is three numbers,
 * so there are no partial updates.
 */
public record CorruptionPacket(PlayerCorruption corruption) implements NetPacket {

    public static CorruptionPacket decode(FriendlyByteBuf buf) {
        return new CorruptionPacket(PlayerCorruption.read(buf));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        corruption.write(buf);
    }
}
