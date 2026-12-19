package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.menu.ResearchTableMenu;
import io.pengudev.arcana.common.menu.ResearchTableMenu.Action;
import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.common.research.puzzle.Hex;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

/**
 * Sent when a player works on a research note at the research table: placing or clearing an
 * aspect, or combining research points. The server checks it against the table they have open.
 *
 * @param containerId the open table menu's id
 * @param action      what they did
 * @param hex         the cell, for placing and clearing
 * @param aspect      the aspect placed or combined into, if any
 * @param count       how many times to combine
 */
public record ResearchTableActionPacket(int containerId, Action action, Hex hex, @Nullable ResourceLocation aspect,
                                        int count)
        implements ServerboundPacket {

    public static ResearchTableActionPacket decode(FriendlyByteBuf buf) {
        return new ResearchTableActionPacket(buf.readVarInt(), buf.readEnum(Action.class),
                new Hex(buf.readVarInt(), buf.readVarInt()), buf.readNullable(FriendlyByteBuf::readResourceLocation),
                buf.readVarInt());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeEnum(action);
        buf.writeVarInt(hex.q());
        buf.writeVarInt(hex.r());
        buf.writeNullable(aspect, FriendlyByteBuf::writeResourceLocation);
        buf.writeVarInt(count);
    }

    @Override
    public void handle(ServerPlayer sender) {
        if (sender.containerMenu instanceof ResearchTableMenu menu && menu.containerId == containerId &&
                menu.stillValid(sender)) {
            Aspect found = aspect != null ? ArcanaAPI.get().aspect().get(aspect) : null;
            menu.perform(sender, action, hex, found, Math.min(count, 64));
        }
    }
}
