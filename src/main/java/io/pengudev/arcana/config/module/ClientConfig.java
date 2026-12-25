package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

/** Settings for each player's own game, never synced from the server. */
@Config(
        id = Constants.MOD_ID + "_client",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/client")
public class ClientConfig {

    @Configurable
    @Configurable.Comment({
            "Show the aspects of items you have scanned in their tooltips whenever you hover them",
            "in an inventory. When off, they only show while holding the scanner over them."
    })
    public boolean showScannedAspectsInTooltips = true;

    @Configurable
    @Configurable.Comment({
            "Show the recipe book button at the arcane crafting table. When off, the table has no",
            "recipe book, though crafting tables keep theirs."
    })
    public boolean arcaneTableRecipeBook = true;
}
