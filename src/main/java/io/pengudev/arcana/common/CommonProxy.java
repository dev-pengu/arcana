package io.pengudev.arcana.common;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaCreativeModeTabs;
import io.pengudev.arcana.common.registry.ArcanaEntities;
import io.pengudev.arcana.common.registry.ArcanaFeatures;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.common.registry.ArcanaMobEffects;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.common.registry.ArcanaRegistration;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.common.registry.ArcanaRegistry;
import io.pengudev.arcana.common.registry.ArcanaSounds;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.common.research.KnowledgeUnlocks;
import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.common.research.page.EntryPages;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.datagen.ArcanaDatagen;
import io.pengudev.arcana.integration.ModIntegration;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

public class CommonProxy {

    public CommonProxy(IEventBus eventBus) {
        eventBus.register(this);
        ModIntegration.addEnabledListeners(eventBus, InterModEnqueueEvent.class);
        ArcanaRegistries.init();
        NetworkService.init();
        ArcanaCreativeModeTabs.init();
        ArcanaAspects.init();
        EntryPages.init();
        KnowledgeTriggers.init();
        KnowledgeUnlocks.init();
        ArcanaItems.init();
        ArcanaWandItems.init();
        ArcanaSounds.init();
        ArcanaMobEffects.init();
        ArcanaRecipes.init();
        ArcanaBlocks.init();
        ArcanaBlockEntities.init();
        ArcanaEntities.init();
        ArcanaFeatures.init();
        ModIntegration.registerAll(eventBus, MinecraftForge.EVENT_BUS);
        ArcanaMenus.init();
        ArcanaDatagen.init(eventBus);
        ArcanaRegistration.REGISTRATE.registerRegistrate(eventBus);
    }

    @SubscribeEvent
    public void registerCapabilities(RegisterCapabilitiesEvent e) {
        e.register(VisHandler.class);
        e.register(EssentiaHandler.class);
    }

    @SubscribeEvent
    public void commonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            EntryPages.postRegisterEvent();
            KnowledgeTriggers.postRegisterEvent();
            ScanTargets.postRegisterEvent();
            ArcanaMultiblocks.postRegisterEvent();
            ArcanaWandParts.postRegisterEvent();
            KnowledgeUnlocks.postRegisterEvent();
            ArcanaNodeTypes.postRegisterEvent();
        });
    }

    @SubscribeEvent
    public void loadComplete(FMLLoadCompleteEvent e) {
        ArcanaRegistry.REGISTERED.values().forEach(ArcanaRegistry::freeze);
    }
}
