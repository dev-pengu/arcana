package io.pengudev.arcana.client;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class ClientProxy {

    public ClientProxy(IEventBus eventBus) {
        eventBus.register(this);
    }

    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent e) {
        ClientPacketHandler.checkHandlers();
    }
}
