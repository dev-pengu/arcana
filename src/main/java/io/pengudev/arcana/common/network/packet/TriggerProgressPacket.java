package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import io.netty.buffer.Unpooled;

/**
 * Sends a player all their progress for one trigger type: the type, and a payload only that type's
 * {@link io.pengudev.arcana.common.research.trigger.TriggerProgress} reads. Also says whether the
 * change behind it met a knowledge trigger, for the study toast.
 *
 * @param type    the trigger type
 * @param payload the progress, as the type wrote it
 * @param study   whether the change met a knowledge trigger
 */
public record TriggerProgressPacket(ResourceLocation type, byte[] payload, boolean study) implements NetPacket {

    public static TriggerProgressPacket decode(FriendlyByteBuf buf) {
        return new TriggerProgressPacket(buf.readResourceLocation(), buf.readByteArray(), buf.readBoolean());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(type);
        buf.writeByteArray(payload);
        buf.writeBoolean(study);
    }

    /** The payload, to read. */
    public FriendlyByteBuf payloadBuf() {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(payload));
    }
}
