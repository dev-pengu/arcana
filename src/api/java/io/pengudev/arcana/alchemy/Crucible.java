package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.aspect.AspectList;

/**
 * A crucible, where alchemy is done. Get one with {@link io.pengudev.arcana.module.AlchemyAPI#getCrucible}.
 *
 * <p>
 * A crucible holds water or nothing. Over a heat source (the {@code arcana:crucible_heat_sources} block tag) its
 * water warms each tick until it boils, and it must be boiling for alchemy. Players fill and empty it with
 * buckets; addons can fill it with {@link #fill}, for example from an item or block that makes water. It holds
 * up to {@link #getCapacity()} points of aspect, and wastes the rest as tainted goo.
 */
public interface Crucible {

    /** Returns whether the crucible holds water. */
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
     * showing them.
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
     * Fills the crucible with water if it's empty. Only works on the server. Makes no sound or particles: the
     * caller can, as a bucket plays its pouring sound.
     *
     * @param simulate {@code true} to only check whether it could be filled, changing nothing
     * @return whether it was filled, or with {@code simulate}, would be: {@code false} if it already holds water
     *         or this is the client
     */
    boolean fill(boolean simulate);
}
