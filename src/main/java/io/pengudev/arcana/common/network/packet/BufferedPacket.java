package io.pengudev.arcana.common.network.packet;

public interface BufferedPacket<T> {

    /** Whether this is the first packet of a set, so the client should start a new one */
    boolean first();

    /** Whether this is the last packet of a set, so the client should start using it */
    boolean last();

    /** The data for the chunk */
    T data();
}
