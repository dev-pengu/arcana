package io.pengudev.arcana.integration.curios;

import io.pengudev.arcana.integration.ContentIntegration;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class ModCurios implements ContentIntegration<ModCurios> {

    private static ModCurios INSTANCE;

    public static ModCurios instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModCurios();
        }
        return INSTANCE;
    }

    private void setupClient(FMLClientSetupEvent event) {
        event.enqueueWork(ArcanaCurioRenderers::register);
    }

    @Override
    public <E extends Event> void addListener(IEventBus bus, Class<E> eventType) {
        if (eventType.equals(FMLClientSetupEvent.class)) {
            bus.addListener(this::setupClient);
        }
    }
}
