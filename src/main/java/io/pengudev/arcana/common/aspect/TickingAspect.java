package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.ColorRange;

import java.util.function.Consumer;

public class TickingAspect extends AbstractAspect implements io.pengudev.arcana.aspect.TickingAspect {

    private final Consumer<Object> aspectTickConsumer;

    public TickingAspect(ColorRange colors, Consumer<Object> aspectTickConsumer) {
        super(colors);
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
