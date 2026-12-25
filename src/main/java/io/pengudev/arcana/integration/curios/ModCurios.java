package io.pengudev.arcana.integration.curios;

import io.pengudev.arcana.common.wand.WornDiscounts;
import io.pengudev.arcana.integration.ContentIntegration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import top.theillusivec4.curios.api.event.CurioChangeEvent;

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

    /** Works out a player's discounts from worn gear again when their Curios change. */
    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.addListener((CurioChangeEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                WornDiscounts.update(player);
            }
        });
    }

    @Override
    public <E extends Event> void addListener(IEventBus bus, Class<E> eventType) {
        if (eventType.equals(FMLClientSetupEvent.class)) {
            bus.addListener(this::setupClient);
        }
    }
}
