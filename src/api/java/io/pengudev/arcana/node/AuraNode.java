package io.pengudev.arcana.node;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;

import java.util.List;
import java.util.UUID;

/**
 * An aura node: a natural source of vis, found floating in the world. It holds vis of one or more aspects,
 * each up to its own maximum, and slowly regenerates what is taken, as quickly as its
 * {@linkplain NodeModifier modifier} allows. Get one with
 * {@link io.pengudev.arcana.module.NodeAPI#getNode}.
 *
 * <p>
 * Draining an aspect to nothing harms the node: each time it happens there is a chance the aspect's
 * maximum drops for good, and an aspect whose maximum reaches 0 is lost. When a drain leaves every aspect
 * empty, there is a chance the node collapses and is removed from the world. Stopping short of empty is
 * always safe.
 *
 * <p>
 * Amounts are fractional, as for {@link io.pengudev.arcana.vis.VisHandler}. Maximums are whole. Negative
 * amounts are refused with an {@link IllegalArgumentException}.
 */
public interface AuraNode {

    /**
     * Returns the node's id, unique to it and kept when it is saved. Each node is scanned once, told apart by
     * its id; see {@link io.pengudev.arcana.research.ScanTarget#ofNode}.
     */
    UUID getId();

    /** Returns the node's type. */
    NodeType getNodeType();

    /** Returns the node's strength. */
    NodeModifier getModifier();

    /** Returns the aspects the node has, in the order it was given them, including any it holds none of now. */
    List<Aspect> getAspects();

    /** Returns how much vis of the aspect the node holds now, 0 if it doesn't have the aspect. */
    float getVis(Aspect aspect);

    /** Returns the most vis of the aspect the node can hold, 0 if it doesn't have the aspect. */
    int getMaxVis(Aspect aspect);

    /** Returns the vis the node holds now, without the aspects it holds none of. */
    AspectList getVis();

    /** Returns the most vis of each aspect the node can hold. */
    AspectList getMaxVis();

    /** Returns whether the node holds no vis of any aspect. */
    default boolean isEmpty() {
        return getVis().isEmpty();
    }

    /**
     * Takes vis from the node, as much as it holds. Taking the last of an aspect harms the node, see
     * {@link AuraNode}. A simulated drain never harms it.
     *
     * @param amount   how much, 0 or more
     * @param simulate if {@code true}, only works out how much would be taken
     * @return how much was, or would be, taken
     */
    default float drain(Aspect aspect, float amount, boolean simulate) {
        return drain(aspect, amount, simulate, 1);
    }

    /**
     * Takes vis from the node like {@link #drain(Aspect, float, boolean)}, with the chance that taking the last
     * of an aspect lowers its maximum scaled, as a silver capped device does when it draws.
     *
     * @param amount           how much, 0 or more
     * @param simulate         if {@code true}, only works out how much would be taken
     * @param damageMultiplier scales the chance of harming the node, from 0 (never) up
     * @return how much was, or would be, taken
     */
    float drain(Aspect aspect, float amount, boolean simulate, float damageMultiplier);

    /** Fills every aspect to its maximum. */
    void refill();

    /**
     * Raises an aspect's maximum, and its vis by as much, adding the aspect if the node lacks it. A hungry node
     * grows this way as it eats.
     *
     * @param aspect the aspect to grow
     * @param amount how much to raise its maximum by
     * @param cap    the most the maximum may grow to; an aspect already at or past it is left alone
     */
    void grow(Aspect aspect, int amount, int cap);

    /**
     * Sets an aspect's vis and maximum outright, adding the aspect if the node lacks it, as an unstable node's
     * shifts do. Unlike {@link #drain}, this never harms the node.
     *
     * @param aspect the aspect
     * @param vis    its vis, kept between 0 and the maximum
     * @param max    its maximum; 0 or less removes the aspect
     */
    void set(Aspect aspect, float vis, int max);
}
