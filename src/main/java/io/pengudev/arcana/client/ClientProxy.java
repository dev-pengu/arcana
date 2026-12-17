package io.pengudev.arcana.client;

import io.pengudev.arcana.client.gui.arcanum.CostTooltip;
import io.pengudev.arcana.client.gui.arcanum.PrerequisiteTooltip;
import io.pengudev.arcana.client.gui.arcanum.page.PageLayouts;
import io.pengudev.arcana.client.gui.arcanum.page.RecipeDisplays;
import io.pengudev.arcana.client.model.ArcanumModel;
import io.pengudev.arcana.client.render.ArcanumItemRenderer;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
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
        e.enqueueWork(() -> ItemProperties.register(ArcanaItems.ARCANUM.get(), ArcanumItem.OPEN_PROPERTY,
                (stack, level, entity, seed) -> ArcanumItem.isOpen(stack) ? 1 : 0));
        e.enqueueWork(() -> {
            RecipeDisplays.postRegisterEvent();
            PageLayouts.postRegisterEvent();
        });
    }

    @SubscribeEvent
    public void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(ArcanumModel.LAYER, ArcanumModel::createLayer);
    }

    @SubscribeEvent
    public void registerTooltips(RegisterClientTooltipComponentFactoriesEvent e) {
        e.register(PrerequisiteTooltip.class, PrerequisiteTooltip.Client::new);
        e.register(CostTooltip.class, CostTooltip.Client::new);
    }

    @SubscribeEvent
    public void registerReloadListeners(RegisterClientReloadListenersEvent e) {
        // Only drops the baked model, so it is safe to register before the game's renderers exist.
        e.registerReloadListener((barrier, manager, prepProfiler, applyProfiler, prepExecutor, applyExecutor) -> barrier
                .wait(null).thenRunAsync(ArcanumItemRenderer::modelsReloaded, applyExecutor));
    }
}
