package io.pengudev.arcana.integration;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * An integration that adds content , as opposed to one that only displays information. Its {@link
 * ModIntegration} entry calls it only while the integration is enabled, so it may use the other
 * mod's classes freely.
 */
public interface ContentIntegration<T extends ContentIntegration<T>> {

    /**
     * Registers event listeners, during mod construction: registry and setup events on the mod bus,
     * gameplay events (block interaction, capabilities, our API events) on the Forge bus.
     */
    default void registerEvents(IEventBus modBus, IEventBus forgeBus) {}

    default <E extends Event> void addListener(IEventBus bus, Class<E> eventType) {}
}
