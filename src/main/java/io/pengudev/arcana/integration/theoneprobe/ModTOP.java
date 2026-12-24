package io.pengudev.arcana.integration.theoneprobe;

import io.pengudev.arcana.integration.ContentIntegration;
import io.pengudev.arcana.integration.ModIntegration;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

public class ModTOP implements ContentIntegration<ModTOP> {

    private static ModTOP INSTANCE;

    public static ModTOP instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModTOP();
        }
        return INSTANCE;
    }

    private void registerTOP(InterModEnqueueEvent e) {
        InterModComms.sendTo(
                ModIntegration.TOP.getModId(), TheOneProbePlugin.IMC_METHOD, TheOneProbePlugin::new);
    }

    @Override
    public <E extends Event> void addListener(IEventBus bus, Class<E> eventType) {
        if (eventType.equals(InterModEnqueueEvent.class)) {
            bus.addListener(this::registerTOP);
        }
    }
}
