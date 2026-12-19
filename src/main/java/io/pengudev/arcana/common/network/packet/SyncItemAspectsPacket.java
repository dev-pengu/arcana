package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.item.ItemAspects.Source;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends the server's item aspects to a client. Large sets are split across several packets, which
 * the client collects until it receives the one marked {@code last}.
 *
 * @param first   whether this is the first packet of a set, so the client should start a new one
 * @param last    whether this is the last packet of a set, so the client should start using it
 * @param entries this packet's share of the items, their aspects and the tags they came from
 */
public record SyncItemAspectsPacket(boolean first, boolean last, Map<Item, Source> entries)
        implements NetPacket, BufferedPacket<Map<Item, Source>> {

    /** Items per packet, keeping each packet well under Forge's size limit. */
    private static final int ITEMS_PER_PACKET = 1000;

    /** Splits a full set of item aspects into packets. Always returns at least one packet. */
    public static List<SyncItemAspectsPacket> split(Map<Item, Source> all) {
        List<SyncItemAspectsPacket> packets = new ArrayList<>();
        Map<Item, Source> chunk = new LinkedHashMap<>();
        for (Map.Entry<Item, Source> entry : all.entrySet()) {
            chunk.put(entry.getKey(), entry.getValue());
            if (chunk.size() == ITEMS_PER_PACKET) {
                packets.add(new SyncItemAspectsPacket(packets.isEmpty(), false, chunk));
                chunk = new LinkedHashMap<>();
            }
        }
        if (!chunk.isEmpty() || packets.isEmpty()) {
            packets.add(new SyncItemAspectsPacket(packets.isEmpty(), true, chunk));
        } else {
            SyncItemAspectsPacket lastFull = packets.remove(packets.size() - 1);
            packets.add(new SyncItemAspectsPacket(lastFull.first(), true, lastFull.entries()));
        }
        return packets;
    }

    public static SyncItemAspectsPacket decode(FriendlyByteBuf buf) {
        boolean first = buf.readBoolean();
        boolean last = buf.readBoolean();
        int size = buf.readVarInt();
        Map<Item, Source> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            Item item = buf.readById(BuiltInRegistries.ITEM);
            AspectList aspects = AspectList.read(buf);
            TagKey<Item> tag = buf.readBoolean() ? TagKey.create(Registries.ITEM, buf.readResourceLocation()) : null;
            if (item != null) {
                entries.put(item, new Source(aspects, tag));
            }
        }
        return new SyncItemAspectsPacket(first, last, entries);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(first);
        buf.writeBoolean(last);
        buf.writeVarInt(entries.size());
        entries.forEach((item, source) -> {
            buf.writeId(BuiltInRegistries.ITEM, item);
            source.aspects().write(buf);
            buf.writeBoolean(source.tag() != null);
            if (source.tag() != null) {
                buf.writeResourceLocation(source.tag().location());
            }
        });
    }

    @Override
    public Map<Item, Source> data() {
        return entries();
    }
}
