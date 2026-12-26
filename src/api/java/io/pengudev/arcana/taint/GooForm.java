package io.pengudev.arcana.taint;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;

/**
 * The form of tainted goo an aspect turns into when it's wasted, for example by a crucible: lighter, ethereal aspects
 * rise as gas, heavier, earthly ones sink as liquid. See {@link Aspect#gooForm()}.
 */
public enum GooForm {

    /** Rises until it meets a ceiling, then spreads under it. */
    GAS,
    /** Sinks until it meets a floor, then spreads over it. */
    LIQUID;

    /**
     * Returns how many primal aspects an aspect is made of, counting down through its parts: 1 for a primal, 2 for
     * a combination of two primals, and so on.
     */
    public static int primalCount(Aspect aspect) {
        if (aspect instanceof CombinationAspect combination) {
            return primalCount(combination.parts().first().get()) + primalCount(combination.parts().second().get());
        }
        return 1;
    }

    /**
     * Returns the form most of a combination's primals take, counting down through its parts; gas when they're
     * evenly split.
     */
    public static GooForm ofParts(CombinationAspect aspect) {
        int[] weights = new int[values().length];
        weigh(aspect, weights);
        return weights[LIQUID.ordinal()] > weights[GAS.ordinal()] ? LIQUID : GAS;
    }

    private static void weigh(Aspect aspect, int[] weights) {
        if (aspect instanceof CombinationAspect combination) {
            weigh(combination.parts().first().get(), weights);
            weigh(combination.parts().second().get(), weights);
        } else {
            weights[aspect.gooForm().ordinal()]++;
        }
    }
}
