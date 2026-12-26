package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_taint",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/taint")
public class TaintConfig {

    @Configurable
    @Configurable.Comment("How many ticks tainted goo takes to rise (gas) or sink (liquid) one block through open air.")
    @Configurable.Range(min = 1, max = 200)
    public int gooMoveTicks = 5;

    @Configurable
    @Configurable.Comment({
            "How many ticks tainted goo takes to move one block through water, lava or another liquid, or through",
            "goo of the other form."
    })
    @Configurable.Range(min = 1, max = 200)
    public int gooThroughLiquidTicks = 2;

    @Configurable
    @Configurable.Comment({
            "How many ticks tainted goo stuck under a ceiling (gas) or on a floor (liquid) waits between spreading one",
            "unit sideways to a neighbor."
    })
    @Configurable.Range(min = 1, max = 200)
    public int gooSpreadTicks = 10;
}
