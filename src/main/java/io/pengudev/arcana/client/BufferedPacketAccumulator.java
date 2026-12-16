package io.pengudev.arcana.client;

import io.pengudev.arcana.common.network.packet.BufferedPacket;

import lombok.Builder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class BufferedPacketAccumulator<K, V, D> {

    private final Map<K, V> accumulator = new LinkedHashMap<>();
    private final BiConsumer<Map<K, V>, D> dataBuilder;
    private final Consumer<Map<K, V>> dataConsumer;

    @Builder
    BufferedPacketAccumulator(BiConsumer<Map<K, V>, D> dataBuilder, Consumer<Map<K, V>> dataConsumer) {
        this.dataBuilder = dataBuilder;
        this.dataConsumer = dataConsumer;
    }

    public void accumulate(BufferedPacket<D> packet) {
        if (packet.first()) {
            accumulator.clear();
        }
        dataBuilder.accept(accumulator, packet.data());
        if (packet.last()) {
            dataConsumer.accept(accumulator);
            accumulator.clear();
        }
    }
}
