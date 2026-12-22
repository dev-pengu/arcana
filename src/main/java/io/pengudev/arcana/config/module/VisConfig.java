package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_vis",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/vis")
public class VisConfig {

    @Configurable
    @Configurable.Comment({
            "How many ticks a normal node takes to regenerate 1 vis of each aspect it is missing.",
            "Bright nodes regenerate twice as fast, pale nodes half as fast, and fading nodes never do."
    })
    @Configurable.Range(min = 1, max = 72000)
    public int regenTicks = 100;

    @Configurable
    @Configurable.Comment({
            "The chance, from 0 to 1, that draining an aspect of a node to nothing lowers that aspect's",
            "maximum for good. An aspect whose maximum reaches 0 is lost."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double drainDamageChance = 0.25;

    @Configurable
    @Configurable.Comment({
            "How much of an aspect's maximum it loses when draining it to nothing damages the node,",
            "from 0 to 1. It always loses at least 1."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double drainDamageFraction = 0.2;

    @Configurable
    @Configurable.Comment({
            "The chance, from 0 to 1, that a node collapses and is destroyed when a drain leaves every",
            "aspect it has empty."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double collapseChance = 0.2;

    @Configurable
    @Configurable.Comment({
            "How much vis of each aspect a casting device draws from a node per second while the player",
            "holds right click on it. Only primal aspects are drawn."
    })
    @Configurable.DecimalRange(min = 0.05, max = 1000.0)
    public double drawPerSecond = 5;
}
