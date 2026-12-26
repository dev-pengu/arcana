package io.pengudev.arcana.aspect;

import io.pengudev.arcana.taint.GooForm;

import it.unimi.dsi.fastutil.Pair;

import java.util.function.Supplier;

/** An aspect made by combining two other aspects, such as ice from fire and chaos. */
public interface CombinationAspect extends Aspect {

    /**
     * Returns the two aspects this one is made from.
     *
     * <p>
     * The parts are suppliers so an aspect can refer to others while they are still being
     * registered. Don't call {@link Supplier#get()} until registration has finished.
     *
     * @return the two parts; their order is not significant
     */
    Pair<Supplier<Aspect>, Supplier<Aspect>> parts();

    /**
     * Returns whether this aspect is one of the sins, such as lust or greed.
     *
     * @return {@code true} for a sin aspect; {@code false} by default
     */
    default boolean isSinful() {
        return false;
    }

    /** Returns the form most of this aspect's primals take, counting down through its parts; gas when even. */
    @Override
    default GooForm gooForm() {
        return GooForm.ofParts(this);
    }
}
