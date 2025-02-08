package io.pengudev.arcana.common;

import com.klikli_dev.modonomicon.data.LoaderRegistry;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.api.ArcanaApi;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.addon.AddonFinder;
import io.pengudev.arcana.api.addon.IArcanaAddon;
import io.pengudev.arcana.api.registry.ArcanaRegistry;
import io.pengudev.arcana.common.core.book.condition.ResearchCompleteCondition;
import io.pengudev.arcana.common.core.research.CorruptionManager;
import io.pengudev.arcana.common.core.research.EssenceManager;
import io.pengudev.arcana.common.core.research.ScanManager;
import io.pengudev.arcana.common.core.research.ResearchManager;
import io.pengudev.arcana.common.data.essence.Essences;
import lombok.Getter;
import lombok.Setter;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;


@Getter
@Setter
public class CommonProxy {
    private ResearchManager researchManager;
    private EssenceManager essenceManager;
    private ScanManager scanManager;
    private CorruptionManager corruptionManager;


    public CommonProxy() {
        IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();
        eventBus.register(this);
    }

    public static void init() {
        ArcanaMod.log().info("Arcana common proxy init");
        ArcanaRegistry.REGISTRIES.values().forEach(ArcanaRegistry::unfreeze);
        Essences.init();


        AddonFinder.getAddons().forEach(IArcanaAddon::intializeAddon);

        ArcanaRegistry.REGISTRIES.values().forEach(ArcanaRegistry::freeze);
    }

    @SubscribeEvent
    public void modConstruct(FMLConstructModEvent event) {
        // this is done to delay initialization of content to be after KJS has set up.
        event.enqueueWork(CommonProxy::init);
    }

    @SubscribeEvent
    public void setup(FMLCommonSetupEvent event) {
        LoaderRegistry.registerConditionLoader(ArcanaConstants.Condition.RESEARCH_COMPLETE, ResearchCompleteCondition::fromJson, ResearchCompleteCondition::fromNetwork);
    }
}
