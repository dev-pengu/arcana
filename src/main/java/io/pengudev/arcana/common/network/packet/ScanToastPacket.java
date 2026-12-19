package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.research.ResearchPoints;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Tells a player what a scan gave them, for the toasts: the research points they gained, and
 * whether it met a knowledge trigger, so there is something new to study in the arcanum. Also sent,
 * with no points, when earning an advancement meets a knowledge trigger.
 *
 * @param points the points gained, by aspect id
 * @param study  whether the scan or advancement met a knowledge trigger
 */
public record ScanToastPacket(Map<ResourceLocation, Integer> points, boolean study) implements NetPacket {

    public static ScanToastPacket decode(FriendlyByteBuf buf) {
        boolean study = buf.readBoolean();
        return new ScanToastPacket(ResearchPoints.read(buf), study);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(study);
        ResearchPoints.write(buf, points);
    }
}
