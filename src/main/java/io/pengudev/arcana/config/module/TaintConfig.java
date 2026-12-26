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

    @Configurable
    @Configurable.Comment({
            "How many seconds of flux flu tainted goo gas gives. Gas doesn't add to flux flu or nausea already",
            "caught: it gives one of the two, each time one wears off."
    })
    @Configurable.Range(min = 1, max = 3600)
    public int gasFluxFluSeconds = 60;

    @Configurable
    @Configurable.Comment({
            "How many seconds of flux flu liquid tainted goo gives, kept topped up for as long as something stands",
            "in it."
    })
    @Configurable.Range(min = 1, max = 3600)
    public int liquidFluxFluSeconds = 30;

    @Configurable
    @Configurable.Comment({
            "How many seconds of nausea tainted goo gas gives as a base amount. Duration scales additively",
            "based on the amount of goo in the block space." })
    @Configurable.Range(min = 0, max = 3600)
    public int baseGasNauseaSeconds = 4;

    @Configurable
    @Configurable.Comment({
            "How much more vis casting costs with flux flu, for each level: 0.25 makes level I cost 1.25 times as",
            "much, level III 1.75 times."
    })
    @Configurable.DecimalRange(min = 0.0, max = 10.0)
    public double fluxFluCostPerLevel = 0.25;

    @Configurable
    @Configurable.Comment({
            "The chance that tainted goo gas loses a unit on each random tick, so that it wears away over a long",
            "time. 0.01 is about two hours a unit at the default randomTickSpeed."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double gasDecayChance = 0.01;

    @Configurable
    @Configurable.Comment({
            "The chance that liquid tainted goo loses a unit on each random tick. 0.04 is about half an hour a unit",
            "at the default randomTickSpeed."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double liquidDecayChance = 0.04;

    @Configurable
    @Configurable.Comment({
            "The chance on each random tick that liquid tainted goo of 2 or more units with air above it turns a unit",
            "of itself into a unit of tainted goo gas above it."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double liquidOffGasChance = 0.5;
}
