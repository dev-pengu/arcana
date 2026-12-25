package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.vis.VisDiscount;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Sends a player the vis discount of each primal from the gear they wear, when they log in and when their armour
 * or Curios change it. All of it each time: primals left out have none.
 */
public record WornDiscountsPacket(Map<ResourceLocation, VisDiscount> discounts) implements NetPacket {

    public static WornDiscountsPacket decode(FriendlyByteBuf buf) {
        return new WornDiscountsPacket(buf.readMap(FriendlyByteBuf::readResourceLocation,
                b -> new VisDiscount(b.readFloat(), b.readFloat())));
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeMap(discounts, FriendlyByteBuf::writeResourceLocation, (b, discount) -> {
            b.writeFloat(discount.additive());
            b.writeFloat(discount.multiplier());
        });
    }
}
