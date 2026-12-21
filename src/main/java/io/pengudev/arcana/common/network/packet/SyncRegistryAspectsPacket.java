package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.RegistryAspects;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends one of the server's {@link RegistryAspects} tables, such as block or potion aspects, to a
 * client, so the scanner can show them. Each table is small enough to fit in one packet.
 *
 * @param table   the table's id
 * @param entries every thing in the table with aspects, by id, and its aspects
 */
public record SyncRegistryAspectsPacket(ResourceLocation table, Map<ResourceLocation, AspectList> entries)
        implements NetPacket {

    public static SyncRegistryAspectsPacket of(RegistryAspects<?> table) {
        return new SyncRegistryAspectsPacket(table.id(), table.allById());
    }

    public static SyncRegistryAspectsPacket decode(FriendlyByteBuf buf) {
        ResourceLocation table = buf.readResourceLocation();
        int size = buf.readVarInt();
        Map<ResourceLocation, AspectList> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            entries.put(buf.readResourceLocation(), AspectList.read(buf));
        }
        return new SyncRegistryAspectsPacket(table, entries);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(table);
        buf.writeVarInt(entries.size());
        entries.forEach((id, aspects) -> {
            buf.writeResourceLocation(id);
            aspects.write(buf);
        });
    }
}
