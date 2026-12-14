package io.pengudev.arcana.datagen;

import io.pengudev.arcana.datagen.recipe.CraftingRecipeProvider;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DatapackData {

  public static void gatherData(GatherDataEvent e) {
    PackOutput output = e.getGenerator().getPackOutput();
    e.getGenerator().addProvider(e.includeServer(), new CraftingRecipeProvider(output));
  }
}
