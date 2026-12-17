package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes aspect amounts whole, for data that becomes research points: points only come whole, so a
 * fraction is rounded up.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WholeAspects {

    public static AspectList roundUp(AspectList aspects, String what) {
        boolean whole = true;
        List<AspectStack> rounded = new ArrayList<>();
        for (AspectStack stack : aspects) {
            float amount = stack.getAmount();
            if (amount != Math.ceil(amount)) {
                ArcanaMod.log().warn("{} has {} {}, which isn't a whole number: rounding it up to {}", what, amount,
                        stack.getAspect().id(), (int) Math.ceil(amount));
                whole = false;
            }
            rounded.add(new AspectStack(stack.getAspect(), (float) Math.ceil(amount)));
        }
        return whole ? aspects : AspectList.of(rounded);
    }

    public static AspectList ceil(AspectList aspects) {
        List<AspectStack> rounded = new ArrayList<>();
        boolean whole = true;
        for (AspectStack stack : aspects) {
            float amount = stack.getAmount();
            whole &= amount == Math.ceil(amount);
            rounded.add(new AspectStack(stack.getAspect(), (float) Math.ceil(amount)));
        }
        return whole ? aspects : AspectList.of(rounded);
    }
}
