package io.pengudev.arcana.api.datagen;

import com.klikli_dev.modonomicon.api.datagen.ModonomiconLanguageProvider;
import com.mojang.logging.LogUtils;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.datagen.research.ResearchModel;
import io.pengudev.arcana.api.datagen.research.trigger.ResearchTriggerModel;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collector;
import java.util.stream.Stream;

public abstract class ResearchProvider implements DataProvider {

    protected static final Logger LOGGER = LogUtils.getLogger();

    public static final Collector<ModonomiconLanguageProvider, ?, Object2ObjectOpenHashMap<String, ModonomiconLanguageProvider>> mapMaker
            = Collector.<ModonomiconLanguageProvider, Object2ObjectOpenHashMap<String, ModonomiconLanguageProvider>, Object2ObjectOpenHashMap<String, ModonomiconLanguageProvider>>of(
            Object2ObjectOpenHashMap::new,
            (map, l) -> map.put(l.locale(), l),
            (m1, m2) -> { m1.putAll(m2); return m1; },
            (map) -> { map.trim(); return map; },
            Collector.Characteristics.UNORDERED);

    protected final PackOutput packOutput;
    protected final ModonomiconLanguageProvider lang;
    protected final Map<String, ModonomiconLanguageProvider> translations;
    protected final Map<ResourceLocation, ResearchModel> researchModels;
    protected final String modId;

    protected ResearchTriggerHelper researchTriggerHelper;

    /**
     * @param defaultLang The LanguageProvider to fill with this book provider. IMPORTANT: the Languag Provider needs to be added to the DataGenerator AFTER the BookProvider.
     */
    public ResearchProvider(PackOutput packOutput, String modId, ModonomiconLanguageProvider defaultLang, ModonomiconLanguageProvider... translations) {
        this.packOutput = packOutput;
        this.modId = modId;
        this.lang = defaultLang;
        this.researchModels = new Object2ObjectOpenHashMap<>();
        this.translations = Stream.concat(Arrays.stream(translations), Stream.of(defaultLang)).collect(mapMaker);

        this.researchTriggerHelper = new ResearchTriggerHelper();
    }

    protected ModonomiconLanguageProvider lang() {
        return this.lang;
    }

    protected ModonomiconLanguageProvider lang(String locale) {
        return this.translations.get(locale);
    }

    protected ResearchTriggerHelper researchTrigger() { return this.researchTriggerHelper; }

    /**
     * Override this to generate your research by calling {@link ResearchProvider#add(ResearchModel)} for each research note
     */
    protected abstract void generateResearch();

    protected ResearchModel add(ResearchModel researchModel) {
        if (this.researchModels.containsKey(researchModel.getId())) {
            throw new IllegalStateException("Duplicate research note " + researchModel.getId());
        }
        this.researchModels.put(researchModel.getId(), researchModel);
        return researchModel;
    }

    protected ResourceLocation modLoc(String name) {
        return new ResourceLocation(this.modId, name);
    }

    protected Path getPath(Path dataFolder, ResearchModel researchModel) {
        ResourceLocation id = researchModel.getId();
        return dataFolder
                .resolve(id.getNamespace())
                .resolve(ArcanaConstants.Data.RESEARCH_DATA_PATH)
                .resolve(id.getPath() + ".json");
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        Path dataFolder = this.packOutput.getOutputFolder(PackOutput.Target.DATA_PACK);

        this.generateResearch();

        for (var researchModel : this.researchModels.values()) {
            Path researchPath = this.getPath(dataFolder, researchModel);
            futures.add(DataProvider.saveStable(cache, researchModel.toJson(), researchPath));
        }

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public @NotNull String getName() {
        return "Research: " + this.modId;
    }
}
