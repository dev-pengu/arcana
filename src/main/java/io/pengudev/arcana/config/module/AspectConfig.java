package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_aspects",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/aspects")
public class AspectConfig {

    @Configurable
    @Configurable.Comment({
            "Work out the aspects of items that have no entry in the item_aspects datapack files",
            "from the recipes that make them. Takes effect on the next world load or /reload."
    })
    public boolean deriveAspectsFromRecipes = true;

    @Configurable
    @Configurable.Comment({
            "How much of its ingredients' aspects a crafted item keeps, from 0 to 1.",
            "0.75 means an item made from ingredients worth 8 Metal is worth 6 Metal."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double recipeAspectRetention = 0.75;
}
