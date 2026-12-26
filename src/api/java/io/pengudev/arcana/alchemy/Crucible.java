package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.aspect.AspectList;

/**
 * A crucible, where alchemy is done. Get one with {@link io.pengudev.arcana.module.AlchemyAPI#getCrucible}.
 *
 * <p>
 * A crucible holds up to {@link #WATER_CAPACITY} millibuckets of water. Over a heat source (the
 * {@code arcana:crucible_heat_sources} block tag) its water warms each tick until it boils, and it must be boiling
 * for alchemy. Players fill it with a water bucket and empty it with a bucket when full, and rain adds
 * {@link #WATER_PER_CRAFT} at a time. Pipes fill it through its fluid handler capability, any amount of water at a
 * time, but can't drain it; addons can also fill it with {@link #fill}. It holds up to {@link #getCapacity()} points
 * of aspect, and wastes the rest as tainted goo.
 *
 * <p>
 * Each item thrown in that crafts an alchemy recipe, however many times, boils away {@link #WATER_PER_CRAFT}, and
 * overflowing its capacity boils away all of it. Boiled dry, the crucible keeps its aspects: nothing dissolves and
 * they don't decay until it's refilled and boiling again.
 */
public interface Crucible {

    /** How much water a full crucible holds, in millibuckets: a bucket. */
    int WATER_CAPACITY = 1000;

    /** How much water each craft boils away, in millibuckets: a quarter of a full crucible. */
    int WATER_PER_CRAFT = WATER_CAPACITY / 4;

    /** Returns how much water the crucible holds, in millibuckets, from 0 to {@link #WATER_CAPACITY}. */
    int getWater();

    /** Returns whether the crucible holds any water. */
    boolean hasWater();

    /** Returns whether the crucible's water is boiling, so it's ready for alchemy. */
    boolean isBoiling();

    /**
     * Returns how warm the water is, in ticks spent over a heat source: 0 when cold or empty, up to
     * {@link #getBoilTicks()}, when it boils.
     */
    int getHeatLevel();

    /** Returns how many ticks over a heat source the water takes to boil, from Arcana's config. */
    int getBoilTicks();

    /**
     * Returns the aspects dissolved in the crucible's water. Items with aspects dropped into boiling water dissolve,
     * adding their whole stack's aspects; items with none are left floating. Emptying the water wastes them. On a
     * client this is what the server last sent, including aspects the player hasn't discovered: hide those when
     * showing them. Emptying means pouring the water out (with a bucket or by hand): boiling it dry keeps them.
     */
    AspectList getAspects();

    /**
     * Returns how many points of aspect the crucible holds, all aspects together, from Arcana's config. Aspects
     * dissolved beyond it are wasted.
     *
     * <p>
     * Wasted aspects become tainted goo, released above the crucible: {@value #GOO_POINTS_PER_BLOCK} points of primal
     * aspect make a full block, a combination counting as the primals it's made of. Aspects are also wasted when the
     * water is emptied or the crucible broken, and decay when left too long in boiling water with nothing dissolved
     * or crafted: a combination into its two parts, a primal into goo.
     */
    int getCapacity();

    /** How many points of primal aspect make a full block of tainted goo when wasted. */
    int GOO_POINTS_PER_BLOCK = 100;

    /**
     * Fills the crucible to full if it isn't already. Only works on the server. Makes no sound or particles: the
     * caller can, as a bucket plays its pouring sound.
     *
     * @param simulate {@code true} to only check whether it could be filled, changing nothing
     * @return whether it was filled, or with {@code simulate}, would be: {@code false} if it's already full or
     *         this is the client
     */
    boolean fill(boolean simulate);
}
