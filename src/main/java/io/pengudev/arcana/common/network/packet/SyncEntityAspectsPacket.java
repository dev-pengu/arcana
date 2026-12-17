package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends the server's entity aspects to a client, so the scanner can show them. There are few enough
 * kinds of entity to fit in one packet.
 *
 * @param entries every kind of entity with aspects, and its aspects
 */
public record SyncEntityAspectsPacket(Map<EntityType<?>, AspectList> entries) implements NetPacket {

    public static SyncEntityAspectsPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<EntityType<?>, AspectList> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            EntityType<?> type = buf.readById(BuiltInRegistries.ENTITY_TYPE);
            AspectList aspects = AspectList.read(buf);
            if (type != null) {
                entries.put(type, aspects);
            }
        }
        return new SyncEntityAspectsPacket(entries);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entries.size());
        entries.forEach((type, aspects) -> {
            buf.writeId(BuiltInRegistries.ENTITY_TYPE, type);
            aspects.write(buf);
        });
    }
}
