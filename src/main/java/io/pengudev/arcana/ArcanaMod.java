package io.pengudev.arcana;

import com.mojang.logging.LogUtils;
import io.pengudev.arcana.api.ArcanaApi;
import io.pengudev.arcana.client.ClientProxy;
import io.pengudev.arcana.common.CommonProxy;
import io.pengudev.arcana.common.core.InternalMethodHandler;
import io.pengudev.arcana.common.core.research.CorruptionManager;
import io.pengudev.arcana.common.core.research.EssenceManager;
import io.pengudev.arcana.common.core.research.ScanManager;
import io.pengudev.arcana.common.core.research.ResearchManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(ArcanaMod.MODID)
public class ArcanaMod
{
    public static final String MODID = "arcana";
    private static final Logger LOGGER = LogUtils.getLogger();
    public static CommonProxy proxy;

    public ArcanaMod() {
        ArcanaApi.instance = this;
        ArcanaApi.internalMethodHandler = new InternalMethodHandler();
        proxy = DistExecutor.unsafeRunForDist(() -> ClientProxy::new, () -> CommonProxy::new);
        proxy.setResearchManager(new ResearchManager());
        proxy.setCorruptionManager(new CorruptionManager());
        proxy.setEssenceManager(new EssenceManager());
        proxy.setScanManager(new ScanManager());
        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }



    public static ResourceLocation rl(String id) {
        return new ResourceLocation(ArcanaMod.MODID, id);
    }

    public static Logger log() {
        return LOGGER;
    }
}
