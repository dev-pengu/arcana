package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_alchemy",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/alchemy")
public class AlchemyConfig {

    @Configurable
    @Configurable.Comment({
            "How many ticks a crucible of water takes to come to the boil over a heat source. Once off the",
            "heat it cools by one tick's worth each tick, and stops boiling straight away."
    })
    @Configurable.Range(min = 1, max = 72000)
    public int boilTicks = 100;

    @Configurable
    @Configurable.Comment({
            "The chance each time rain falls on an empty crucible that it fills with water. A vanilla cauldron",
            "uses 0.05 per level, and needs three levels to fill; 0 turns rain filling off."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double rainFillChance = 0.05;

    @Configurable
    @Configurable.Comment({
            "How many points of aspect a crucible holds, all aspects together. What's dissolved beyond that is",
            "wasted, released above the crucible as tainted goo."
    })
    @Configurable.Range(min = 1, max = 100000)
    public int capacity = 128;

    @Configurable
    @Configurable.Comment({
            "How many ticks aspects can sit in a boiling crucible with nothing dissolved or crafted before they",
            "start to decay: a combination aspect into its two parts, a primal into tainted goo. Time off the boil",
            "doesn't count, and doesn't reset it."
    })
    @Configurable.Range(min = 1, max = 1728000)
    public int decayDelayTicks = 1200;

    @Configurable
    @Configurable.Comment("Once aspects are decaying, how many ticks pass between each point that decays.")
    @Configurable.Range(min = 1, max = 72000)
    public int decayIntervalTicks = 20;
}
