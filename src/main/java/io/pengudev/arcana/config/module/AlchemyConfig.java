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
}
