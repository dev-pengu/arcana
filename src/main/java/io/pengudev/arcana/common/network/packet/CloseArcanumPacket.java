package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent by a client that has stopped reading the arcanum, so the server closes the book in the
 * player's hand and everyone else sees it shut.
 */
public record CloseArcanumPacket() implements ServerboundPacket {

    public static CloseArcanumPacket decode(FriendlyByteBuf buf) {
        return new CloseArcanumPacket();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {}

    @Override
    public void handle(ServerPlayer sender) {
        if (ArcanumItem.closeHeld(sender)) {
            ArcanumItem.playSound(sender, false);
        }
    }
}
