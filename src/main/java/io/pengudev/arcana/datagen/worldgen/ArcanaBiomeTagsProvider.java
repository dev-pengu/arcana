package io.pengudev.arcana.datagen.worldgen;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ArcanaBiomeTagsProvider extends BiomeTagsProvider {

    public ArcanaBiomeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                                   @Nullable ExistingFileHelper files) {
        super(output, registries, Constants.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        // TODO Add the taint biomes once they exist.
        tag(CustomTags.TAINTED_LANDS);
    }
}
