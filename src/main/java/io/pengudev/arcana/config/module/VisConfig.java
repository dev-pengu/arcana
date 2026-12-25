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

    @Configurable
    @Configurable.Comment({
            "How many ticks a casting device whose core regenerates a primal (sugar cane, ice, blaze,",
            "obsidian, arcane stone, bone) takes to regenerate 1 vis of it while carried."
    })
    @Configurable.Range(min = 1, max = 72000)
    public int deviceRegenTicks = 100;

    @Configurable
    @Configurable.Comment({
            "How full, from 0 to 1 of its capacity, a regenerating casting device refills its primal to.",
            "It never regenerates past this."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double deviceRegenLimit = 1.0;

    @Configurable
    @Configurable.Comment("How many times faster a casting device with mechanical caps draws vis from nodes.")
    @Configurable.DecimalRange(min = 1.0, max = 100.0)
    public double mechanicalDrawMultiplier = 1.5;

    @Configurable
    @Configurable.Comment({
            "Scales the chance that a casting device with silver caps harms a node when it drains an aspect",
            "to nothing, from 0 (never) to 1 (as often as any other device)."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double silverNodeDamageMultiplier = 0.5;

    @Configurable
    @Configurable.Comment({
            "The least, from 0 to 1, that discounts can bring a vis cost down to: 0.1 is never less than a",
            "tenth of the cost, however many discounts apply."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double minimumVisCost = 0.1;

    @Configurable
    @Configurable.Comment({
            "How much less vis, from 0 to 1, a casting device with a minor vis discount (greatwood core)",
            "spends. Discounts add up."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double minorVisDiscount = 0.05;

    @Configurable
    @Configurable.Comment({
            "How much less vis, from 0 to 1, a casting device with a vis discount (silverwood core) spends.",
            "Discounts add up."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double visDiscount = 0.10;

    @Configurable
    @Configurable.Comment({
            "How much less vis, from 0 to 1, a casting device with a crafting discount (eucalyptus or sugar",
            "cane core, leather caps) spends on arcane crafting. Discounts add up."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double craftingDiscount = 0.10;

    @Configurable
    @Configurable.Comment({
            "How much less of one primal, from 0 to 1, a casting device with that primal's discount (bamboo,",
            "prismarine, quartz, amber or honey caps) spends. Discounts add up."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double primalDiscount = 0.20;

    @Configurable
    @Configurable.Comment({
            "How much less vis, from 0 to 1, a player wearing the Goggles of Revealing spends with a casting",
            "device. Discounts add up."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double gogglesVisDiscount = 0.05;

    @Configurable
    @Configurable.Comment({
            "Whether hungry nodes pull in entities and items, rip up blocks and grow from what they eat.",
            "When off, hungry nodes behave like normal nodes."
    })
    public boolean hungryEnabled = true;

    @Configurable
    @Configurable.Comment("How many blocks away a hungry node's pull reaches. It is gentle at this edge.")
    @Configurable.DecimalRange(min = 1.0, max = 64.0)
    public double hungryPullRadius = 12;

    @Configurable
    @Configurable.Comment({
            "Within this many blocks of a hungry node, its pull can't be escaped. The pull grows stronger",
            "from the edge of hungryPullRadius to here."
    })
    @Configurable.DecimalRange(min = 0.0, max = 64.0)
    public double hungryLethalRadius = 2;

    @Configurable
    @Configurable.Comment("How many seconds each spurt of a hungry node's suction lasts.")
    @Configurable.DecimalRange(min = 0.05, max = 600.0)
    public double hungryPullSeconds = 2;

    @Configurable
    @Configurable.Comment("How many seconds a hungry node rests between spurts of suction.")
    @Configurable.DecimalRange(min = 0.0, max = 600.0)
    public double hungryRestSeconds = 4;

    @Configurable
    @Configurable.Comment({
            "How hard a hungry node flings players into the air at the start of each spurt, in blocks per",
            "tick of upward speed at the lethal radius. It is weaker further out. 0 turns it off."
    })
    @Configurable.DecimalRange(min = 0.0, max = 5.0)
    public double hungryFlingStrength = 0.9;

    @Configurable
    @Configurable.Comment("How much damage per second a hungry node deals to living things touching it. 4 is 2 hearts.")
    @Configurable.DecimalRange(min = 0.0, max = 1000.0)
    public double hungryDamagePerSecond = 4;

    @Configurable
    @Configurable.Comment("How many blocks away a hungry node can rip blocks out of the ground.")
    @Configurable.DecimalRange(min = 0.0, max = 32.0)
    public double hungryBlockRadius = 8;

    @Configurable
    @Configurable.Comment("How many blocks a hungry node rips out at the start of each spurt.")
    @Configurable.Range(min = 0, max = 64)
    public int hungryBlocksPerSpurt = 1;

    @Configurable
    @Configurable.Comment({
            "Blocks hungry nodes never rip out, as ids (minecraft:glass) or tags (#minecraft:logs). Blocks in",
            "the #arcana:hungry_node_immune tag, unbreakable blocks, blocks with a hardness of 5 or more,",
            "liquids and blocks holding things, like chests, are never taken either."
    })
    public String[] hungryBlockBlacklist = new String[0];

    @Configurable
    @Configurable.Comment({
            "The most an aspect of a node can grow to, by a hungry node eating or an unstable node shifting.",
            "Nodes are drawn bigger the more they hold, so this also keeps them from growing huge."
    })
    @Configurable.Range(min = 1, max = 100000)
    public int maxGrownAspect = 250;

    @Configurable
    @Configurable.Comment("On average, how many seconds apart an unstable node's vis and maximums shift.")
    @Configurable.DecimalRange(min = 1.0, max = 72000.0)
    public double unstableShiftSeconds = 30;

    @Configurable
    @Configurable.Comment({
            "How far each shift can move an unstable node's vis of an aspect, up or down, as a fraction",
            "of that aspect's maximum, from 0 to 1."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double unstableVisShift = 0.25;

    @Configurable
    @Configurable.Comment("The chance, from 0 to 1, that a shift also moves an aspect's maximum up or down.")
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double unstableMaxShiftChance = 0.3;

    @Configurable
    @Configurable.Comment({
            "How far a shift can move an aspect's maximum, as a fraction of it, from 0 to 1. It always moves",
            "by at least 1, never below 1 or above maxGrownAspect."
    })
    @Configurable.DecimalRange(min = 0.0, max = 1.0)
    public double unstableMaxShift = 0.1;

    @Configurable
    @Configurable.Comment({
            "On average, how many seconds apart an unstable node drops an aspect orb. 0 turns orbs off."
    })
    @Configurable.DecimalRange(min = 0.0, max = 72000.0)
    public double unstableOrbSeconds = 60;

    @Configurable
    @Configurable.Comment({
            "How much vis of a primal aspect each orb an unstable node drops holds. The node loses as much,",
            "but never its last vis of an aspect, so dropping orbs doesn't harm it."
    })
    @Configurable.DecimalRange(min = 0.1, max = 1000.0)
    public double unstableOrbVis = 3;

    @Configurable
    @Configurable.Comment({
            "How much of an aspect's current vis a broken node turns into each essence of that aspect.",
            "Each aspect drops its whole number of essences; vis left over is lost."
    })
    @Configurable.Range(min = 1, max = 64)
    public int nodeVisPerEssence = 12;
}
