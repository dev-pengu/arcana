package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

/**
 * A jar of essentia: one aspect, up to {@link #CAPACITY} units of it. Get one with
 * {@link io.pengudev.arcana.module.AlchemyAPI#getJar}.
 *
 * <p>
 * Essentia only goes in and comes out through the top, by an essentia pipe. A jar with a label holds only the
 * label's aspect: a label put on a jar takes the aspect the jar holds, or, on an empty jar, the first aspect put in,
 * and keeps it when the jar is emptied. A broken jar keeps its essentia and label.
 *
 * <p>
 * Pipes reach a jar's top through the {@link EssentiaHandler} capability, asked for on {@link Direction#UP}. The
 * kinds of jar differ:
 * <ul>
 * <li>a <b>void jar</b> takes essentia of its aspect even when full, and destroys what doesn't fit;
 * <li>a <b>secure jar</b> keeps its essentia safe: a {@link io.pengudev.arcana.aspect.TickingAspect} in it doesn't
 * tick, and nothing outside reaches in to change it (see {@link #isSecure()});
 * <li>a <b>vacuum jar</b> pulls essentia in from the essentia handler above it;
 * <li>a <b>pressurized jar</b> pushes its essentia out into the essentia handler above it.
 * </ul>
 */
public interface EssentiaJar {

    /** How many units of essentia a jar holds. */
    int CAPACITY = 64;

    /** Returns the aspect the jar holds, or {@link Aspect#EMPTY} if it is empty. */
    Aspect getAspect();

    /** Returns how many units of essentia the jar holds, from 0 to {@link #CAPACITY}. */
    int getAmount();

    /** Returns whether the jar takes essentia of its aspect when full and destroys what doesn't fit. */
    boolean voidsExcess();

    /**
     * Returns whether the jar is secure: its aspect doesn't tick, and effects from outside, such as taint or a
     * scrubber, should leave its essentia alone.
     */
    boolean isSecure();

    /** Returns whether the jar has a label. */
    boolean hasLabel();

    /**
     * Returns the aspect on the jar's label, or {@code null} if it has none or its label is still blank (put on an
     * empty jar and not yet filled).
     */
    @Nullable
    Aspect getLabelAspect();

    /** Returns whether essentia of the aspect could go in from a side, ignoring how full the jar is. */
    boolean accepts(Aspect aspect, Direction side);

    /**
     * Puts essentia into the jar from a side. Server only.
     *
     * @param aspect   the aspect to put in
     * @param amount   how many units to put in
     * @param side     the side of the jar it comes in through; only {@link Direction#UP} takes essentia
     * @param simulate {@code true} to only work out how much would go in
     * @return how many units went in, or would have; for a jar that {@linkplain #voidsExcess() voids excess}, what
     *         didn't fit counts as gone in
     */
    int insert(Aspect aspect, int amount, Direction side, boolean simulate);

    /**
     * Takes essentia out of the jar from a side. Server only. Emptied, a labelled jar still only takes its label's
     * aspect.
     *
     * @param aspect   the aspect to take; nothing comes out unless the jar holds it
     * @param amount   how many units to take
     * @param side     the side of the jar it goes out through; only {@link Direction#UP} gives essentia
     * @param simulate {@code true} to only work out how much would come out
     * @return how many units came out, or would have
     */
    int extract(Aspect aspect, int amount, Direction side, boolean simulate);
}
