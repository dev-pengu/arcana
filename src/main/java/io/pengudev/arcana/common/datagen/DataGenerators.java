package io.pengudev.arcana.common.datagen;

import com.klikli_dev.modonomicon.api.datagen.LanguageProviderCache;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.datagen.book.ArcanaBookProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = ArcanaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        var enUsCache = new LanguageProviderCache("en_us");

        generator.addProvider(event.includeServer(), new ArcanaBookProvider(generator.getPackOutput(), enUsCache));
    }
}
