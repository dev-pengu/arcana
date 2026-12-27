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
            "The chance each time rain falls on a crucible that isn't full that it gains a quarter of its water, as",
            "a vanilla cauldron gains a level; 0 turns rain filling off."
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

    @Configurable
    @Configurable.Comment({
            "How many ticks pass between each time a vacuum jar pulls essentia from, or a pressurized jar pushes",
            "essentia into, what's above it."
    })
    @Configurable.Range(min = 1, max = 1200)
    public int jarTransferTicks = 5;

    @Configurable
    @Configurable.Comment("How many units of essentia a vacuum or pressurized jar moves each time.")
    @Configurable.Range(min = 1, max = 64)
    public int jarTransferAmount = 4;

    @Configurable
    @Configurable.Comment("How many ticks pass between each time an essentia pump draws essentia from behind it.")
    @Configurable.Range(min = 1, max = 1200)
    public int pumpTicks = 20;

    @Configurable
    @Configurable.Comment("How many ticks pass between draws for an essentia pump with a level 1 speed upgrade.")
    @Configurable.Range(min = 1, max = 1200)
    public int pumpSpeedUpgradeTicks = 10;

    @Configurable
    @Configurable.Comment("How many ticks pass between draws for an essentia pump with a level 2 speed upgrade.")
    @Configurable.Range(min = 1, max = 1200)
    public int pumpSpeedUpgrade2Ticks = 5;

    @Configurable
    @Configurable.Comment({
            "How many pipes away a vacuum jar draws essentia from: essentia it can take, in pipes within this many",
            "of its top, heads for it."
    })
    @Configurable.Range(min = 1, max = 1024)
    public int vacuumRange = 64;

    @Configurable
    @Configurable.Comment({
            "How many ticks pass between transfers from each storage an advanced essentia pipe extracts from. Each",
            "transfer moves as much as the network's storage can take."
    })
    @Configurable.Range(min = 1, max = 1200)
    public int advancedPipeTicks = 3;

    @Configurable
    @Configurable.Comment("How many pipes away an advanced essentia pipe network sends essentia.")
    @Configurable.Range(min = 1, max = 4096)
    public int advancedPipeRange = 256;
}
