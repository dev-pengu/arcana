package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket.File;
import io.pengudev.arcana.common.research.ResearchData;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends the server's knowledge, research tabs and research entries to a client, in their datapack
 * file format, for the client to link the same way the server did. Large sets are split across
 * several packets, which the client collects until it receives the one marked {@code last}.
 *
 * @param first whether this is the first packet of a set, so the client should start a new one
 * @param last  whether this is the last packet of a set, so the client should start using it
 * @param files this packet's share of the files
 */
public record SyncResearchDataPacket(boolean first, boolean last, List<File> files)
        implements NetPacket, BufferedPacket<List<File>> {

    /** Roughly how many characters of JSON go in one packet, keeping it well under Forge's size limit. */
    private static final int CHARS_PER_PACKET = 256 * 1024;
    /** The longest single file that can be sent. */
    private static final int MAX_FILE_LENGTH = 1024 * 1024;

    @Override
    public List<File> data() {
        return files();
    }

    public enum Kind {
        KNOWLEDGE,
        TAB,
        ENTRY
    }

    /** One file: what it is, its id and its JSON. */
    public record File(Kind kind, ResourceLocation id, String json) {}

    /** Splits a full set of research data into packets. Always returns at least one packet. */
    public static List<SyncResearchDataPacket> split(ResearchData data) {
        List<File> all = new ArrayList<>();
        data.knowledge().values().forEach(k -> all.add(new File(Kind.KNOWLEDGE, k.id(), k.serialize().toString())));
        data.tabs().values().forEach(t -> all.add(new File(Kind.TAB, t.id(), t.serialize().toString())));
        data.entries().values().forEach(e -> all.add(new File(Kind.ENTRY, e.id(), e.serialize().toString())));

        List<List<File>> chunks = new ArrayList<>();
        List<File> chunk = new ArrayList<>();
        int chars = 0;
        for (File file : all) {
            if (!chunk.isEmpty() && chars + file.json().length() > CHARS_PER_PACKET) {
                chunks.add(chunk);
                chunk = new ArrayList<>();
                chars = 0;
            }
            chunk.add(file);
            chars += file.json().length();
        }
        chunks.add(chunk);

        List<SyncResearchDataPacket> packets = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            packets.add(new SyncResearchDataPacket(i == 0, i == chunks.size() - 1, chunks.get(i)));
        }
        return packets;
    }

    public static SyncResearchDataPacket decode(FriendlyByteBuf buf) {
        boolean first = buf.readBoolean();
        boolean last = buf.readBoolean();
        int size = buf.readVarInt();
        List<File> files = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            files.add(new File(buf.readEnum(Kind.class), buf.readResourceLocation(), buf.readUtf(MAX_FILE_LENGTH)));
        }
        return new SyncResearchDataPacket(first, last, files);
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(first);
        buf.writeBoolean(last);
        buf.writeVarInt(files.size());
        for (File file : files) {
            buf.writeEnum(file.kind());
            buf.writeResourceLocation(file.id());
            buf.writeUtf(file.json(), MAX_FILE_LENGTH);
        }
    }
}
