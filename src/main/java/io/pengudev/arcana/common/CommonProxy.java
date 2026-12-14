package io.pengudev.arcana.common;

import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaCreativeModeTabs;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMenus;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.common.registry.ArcanaRegistrate;
import io.pengudev.arcana.common.registry.ArcanaRegistration;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.common.registry.ArcanaRegistry;
import io.pengudev.arcana.common.registry.ArcanaSounds;
import io.pengudev.arcana.datagen.ArcanaDatagen;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

public class CommonProxy {

  public CommonProxy(IEventBus eventBus) {
    eventBus.register(this);
    ArcanaRegistries.init();
    NetworkService.init();
    ArcanaCreativeModeTabs.init();
    ArcanaAspects.init();
    ArcanaItems.init();
    ArcanaSounds.init();
    ArcanaRecipes.init();
    ArcanaBlocks.init();
    ArcanaBlockEntities.init();
    ArcanaMenus.init();
    ArcanaDatagen.init(eventBus);
    ArcanaRegistration.REGISTRATE.registerRegistrate(eventBus);
  }

  @SubscribeEvent
  public void commonSetup(FMLCommonSetupEvent e) {

  }

  @SubscribeEvent
  public void enqueueIMC(InterModEnqueueEvent e) {

  }

  @SubscribeEvent
  public void loadComplete(FMLLoadCompleteEvent e) {
    ArcanaRegistry.REGISTERED.values().forEach(ArcanaRegistry::freeze);
  }
}
