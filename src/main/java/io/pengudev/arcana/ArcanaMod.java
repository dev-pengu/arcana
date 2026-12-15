package io.pengudev.arcana;

import io.pengudev.arcana.client.ClientProxy;
import io.pengudev.arcana.common.ArcanaAPIImpl;
import io.pengudev.arcana.common.CommonProxy;
import io.pengudev.arcana.config.ConfigModules;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Constants.MOD_ID)
public class ArcanaMod {

    private static final Logger LOGGER = LoggerFactory.getLogger(ArcanaMod.class);

    public ArcanaMod(FMLJavaModLoadingContext context) {
        log().info("{} is initializing...", Constants.MOD_NAME);
        ArcanaAPIImpl.install();
        ConfigModules.registerAll();
        IEventBus bus = context.getModEventBus();
        new CommonProxy(bus);
        if (FMLEnvironment.dist.isClient()) {
            new ClientProxy(bus);
        }
    }

    public static ResourceLocation rl(String id) {
        return new ResourceLocation(Constants.MOD_ID, id);
    }

    public static Logger log() {
        return LOGGER;
    }
}
