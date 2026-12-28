package io.pengudev.arcana.datagen;

import io.pengudev.arcana.datagen.aspect.ArcanaBlockAspectProvider;
import io.pengudev.arcana.datagen.aspect.ArcanaEnchantmentAspectProvider;
import io.pengudev.arcana.datagen.aspect.ArcanaEntityAspectProvider;
import io.pengudev.arcana.datagen.aspect.ArcanaItemAspectProvider;
import io.pengudev.arcana.datagen.aspect.ArcanaNodeAspectProvider;
import io.pengudev.arcana.datagen.aspect.ArcanaPotionAspectProvider;
import io.pengudev.arcana.datagen.integration.CuriosSlotsProvider;
import io.pengudev.arcana.datagen.recipe.AlchemyRecipeProvider;
import io.pengudev.arcana.datagen.recipe.CraftingRecipeProvider;
import io.pengudev.arcana.datagen.recipe.MagicalDeviceRecipeProvider;
import io.pengudev.arcana.datagen.recipe.WoodRecipesProvider;
import io.pengudev.arcana.datagen.research.ArcanaResearchProvider;
import io.pengudev.arcana.datagen.worldgen.ArcanaBiomeTagsProvider;
import io.pengudev.arcana.datagen.worldgen.ArcanaWorldgenProvider;

import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DatapackData {

    public static void gatherData(GatherDataEvent e) {
        PackOutput output = e.getGenerator().getPackOutput();
        e.getGenerator().addProvider(e.includeServer(), new CraftingRecipeProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new WoodRecipesProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new MagicalDeviceRecipeProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new AlchemyRecipeProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaItemAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaEntityAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaBlockAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaPotionAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaEnchantmentAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaNodeAspectProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaResearchProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new ArcanaWorldgenProvider(output, e.getLookupProvider()));
        e.getGenerator().addProvider(e.includeServer(), new CuriosSlotsProvider(output));
        e.getGenerator().addProvider(e.includeClient(), new PhialOverlayProvider(output));
        e.getGenerator().addProvider(e.includeServer(),
                new ArcanaBiomeTagsProvider(output, e.getLookupProvider(), e.getExistingFileHelper()));
    }
}
