package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Tells a player their scan failed because something scanned has an aspect they can't discover yet,
 * so the scanner can say they lack the knowledge.
 *
 * @param target what was scanned
 */
public record ScanLackingPacket(ScanTarget target) implements NetPacket {

    public static ScanLackingPacket decode(FriendlyByteBuf buf) {
        ScanTarget target = ScanTarget.parse(buf.readUtf());
        return new ScanLackingPacket(target);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(target.toString());
    }
}
