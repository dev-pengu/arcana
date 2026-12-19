package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Set;

/**
 * Sends a player what they have scanned. On login, or after scans are forgotten, {@code replace} is
 * set and the targets are all of them; after a new scan they are only the new one, to add.
 *
 * @param targets the scanned targets
 * @param replace whether these are all the player's scans, replacing what the client had
 */
public record ScansPacket(Set<ScanTarget> targets, boolean replace) implements NetPacket {

    public static ScansPacket decode(FriendlyByteBuf buf) {
        boolean replace = buf.readBoolean();
        return new ScansPacket(PlayerScans.read(buf), replace);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(replace);
        PlayerScans.write(buf, targets);
    }
}
