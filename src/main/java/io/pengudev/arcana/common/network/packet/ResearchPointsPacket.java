package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.research.ResearchPoints;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Sends a player their research points. On login or a reset, {@code replace} is set and the points
 * are all of them. After any other change they are only the aspects that changed, with their new
 * counts, a count of zero meaning none are left.
 *
 * <p>
 * The counts sent are totals, not differences, so applying a packet twice changes nothing and the
 * client can't drift from the server.
 *
 * @param points  counts by aspect id
 * @param replace whether these are all the player's points, replacing what the client had
 */
public record ResearchPointsPacket(Map<ResourceLocation, Integer> points, boolean replace) implements NetPacket {

    public static ResearchPointsPacket decode(FriendlyByteBuf buf) {
        boolean replace = buf.readBoolean();
        return new ResearchPointsPacket(ResearchPoints.read(buf), replace);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(replace);
        ResearchPoints.write(buf, points);
    }
}
