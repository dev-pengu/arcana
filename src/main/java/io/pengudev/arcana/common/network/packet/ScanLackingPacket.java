package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells a player their scan failed because something scanned has an aspect they can't discover yet,
 * so the scanner can say they lack the knowledge.
 *
 * @param targets what was scanned together, e.g. an item stack's item and parts
 */
public record ScanLackingPacket(List<ScanTarget> targets) implements NetPacket {

    public static ScanLackingPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<ScanTarget> targets = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ScanTarget target = ScanTarget.parse(buf.readUtf());
            if (target != null) {
                targets.add(target);
            }
        }
        return new ScanLackingPacket(List.copyOf(targets));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(targets.size());
        targets.forEach(target -> buf.writeUtf(target.toString()));
    }
}
