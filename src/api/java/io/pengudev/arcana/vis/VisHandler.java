package io.pengudev.arcana.vis;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import java.util.List;

/**
 * Something that holds vis: a separate amount of each aspect it can hold, each up to a capacity. Casting
 * devices hold vis of each primal. Get one from an item stack, block entity or entity with the
 * {@link #CAPABILITY} capability:
 *
 * <pre>{@code
 * stack.getCapability(VisHandler.CAPABILITY).ifPresent(vis -> vis.insert(ArcanaAspects.FIRE, 10, false));
 * }</pre>
 *
 * <p>
 * Asking about, or trying to add or take, an aspect it can't hold does nothing and returns 0. Amounts are
 * fractional, so discounts can leave part of a point. Negative amounts are refused with an
 * {@link IllegalArgumentException}.
 */
public interface VisHandler {

    /** The capability of things that hold vis, as casting devices do. */
    Capability<VisHandler> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    /** Returns the aspects this can hold vis of, in registration order. */
    List<PrimalAspect> getAspects();

    /** Returns how much vis of the aspect this can hold, 0 if it can't hold the aspect. */
    int getCapacity(Aspect aspect);

    /** Returns how much vis of the aspect this holds. */
    float getVis(Aspect aspect);

    /** Returns all the vis this holds, without the aspects it has none of. */
    AspectList getVis();

    /**
     * Adds vis, as much as fits.
     *
     * @param amount   how much, 0 or more
     * @param simulate if {@code true}, only works out how much would be added
     * @return how much was, or would be, added
     */
    float insert(Aspect aspect, float amount, boolean simulate);

    /**
     * Takes vis, as much as this holds.
     *
     * @param amount   how much, 0 or more
     * @param simulate if {@code true}, only works out how much would be taken
     * @return how much was, or would be, taken
     */
    float extract(Aspect aspect, float amount, boolean simulate);

    /** Returns whether this holds at least the vis in the cost. A cost in an aspect this can't hold is never met. */
    default boolean has(AspectList cost) {
        for (AspectStack stack : cost) {
            if (stack.getAmount() > 0 && extract(stack.getAspect(), stack.getAmount(), true) < stack.getAmount()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Takes the cost if this {@linkplain #has(AspectList) holds all of it}, and nothing if it doesn't.
     *
     * @return whether the cost was taken
     */
    default boolean consume(AspectList cost) {
        if (!has(cost)) {
            return false;
        }
        for (AspectStack stack : cost) {
            if (stack.getAmount() > 0) {
                extract(stack.getAspect(), stack.getAmount(), false);
            }
        }
        return true;
    }
}
