package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends the server's aspects of blocks with no item form to a client, so the scanner can show them. There are
 * few enough to fit in one packet.
 *
 * @param entries every block with no item form that has aspects, and its aspects
 */
public record SyncBlockAspectsPacket(Map<Block, AspectList> entries) implements NetPacket {

    public static SyncBlockAspectsPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<Block, AspectList> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            Block block = buf.readById(BuiltInRegistries.BLOCK);
            AspectList aspects = AspectList.read(buf);
            if (block != null) {
                entries.put(block, aspects);
            }
        }
        return new SyncBlockAspectsPacket(entries);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entries.size());
        entries.forEach((block, aspects) -> {
            buf.writeId(BuiltInRegistries.BLOCK, block);
            aspects.write(buf);
        });
    }
}
