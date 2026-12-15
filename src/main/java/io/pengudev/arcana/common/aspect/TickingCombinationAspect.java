package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;

import it.unimi.dsi.fastutil.Pair;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class TickingCombinationAspect extends CombinationAspect implements
                                      io.pengudev.arcana.aspect.TickingCombinationAspect {

    private final Consumer<Object> aspectTickConsumer;

    public TickingCombinationAspect(ColorRange colors, Pair<Supplier<Aspect>, Supplier<Aspect>> parts,
                                    Consumer<Object> aspectTickConsumer) {
        super(colors, parts);
        if (aspectTickConsumer == null) {
            throw new IllegalArgumentException("A ticking aspect requires a tick consumer");
        }
        this.aspectTickConsumer = aspectTickConsumer;
    }

    @Override
    public void aspectTick(Object sender) {
        aspectTickConsumer.accept(sender);
    }
}
