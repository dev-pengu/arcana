package io.pengudev.arcana.api.datagen;

import com.mojang.logging.LogUtils;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.datagen.research.scan.ScanResultModel;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class ScanResultProvider implements DataProvider {

    protected static final Logger LOGGER = LogUtils.getLogger();

    protected final PackOutput packOutput;
    protected final Map<ResourceLocation, ScanResultModel> scanResultModels;
    protected final String modId;

    public ScanResultProvider(PackOutput packOutput, String modId) {
        this.packOutput = packOutput;
        this.modId = modId;
        this.scanResultModels = new Object2ObjectOpenHashMap<>();
    }

    /**
     * Override this to generate your scan results by calling {@link ScanResultProvider#add(ScanResultModel)} for each scan result
     */
    protected abstract void generateScans();

    protected ScanResultModel add(ScanResultModel scanResultModel) {
        if (this.scanResultModels.containsKey(scanResultModel.getId())) {
            throw new IllegalStateException("Duplicate scan result " + scanResultModel.getId());
        }
        this.scanResultModels.put(scanResultModel.getId(), scanResultModel);
        return scanResultModel;
    }

    protected ResourceLocation modLoc(String name) {
        return new ResourceLocation(this.modId, name);
    }

    protected Path getPath(Path dataFolder, ScanResultModel resultModel) {
        ResourceLocation id = resultModel.getId();
        return dataFolder
                .resolve(id.getNamespace())
                .resolve(ArcanaConstants.Data.SCAN_DATA_PATH)
                .resolve(id.getPath() + ".json");
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        Path dataFolder = this.packOutput.getOutputFolder(PackOutput.Target.DATA_PACK);

        this.generateScans();

        for (var scan : this.scanResultModels.values()) {
            Path scanPath = this.getPath(dataFolder, scan);
            futures.add(DataProvider.saveStable(cache, scan.toJson(), scanPath));
        }

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public @NotNull String getName() {
        return "Scans: " + this.modId;
    }
}
