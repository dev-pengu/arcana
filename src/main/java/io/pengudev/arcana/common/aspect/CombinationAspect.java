package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;

import it.unimi.dsi.fastutil.Pair;

import java.util.function.Supplier;

public class CombinationAspect extends AbstractAspect implements
                               io.pengudev.arcana.aspect.CombinationAspect {

    private final Pair<Supplier<Aspect>, Supplier<Aspect>> parts;
    private final boolean sinful;

    public CombinationAspect(ColorRange colors, Pair<Supplier<Aspect>, Supplier<Aspect>> parts) {
        this(colors, parts, false);
    }

    public CombinationAspect(ColorRange colors, Pair<Supplier<Aspect>, Supplier<Aspect>> parts, boolean isSinful) {
        super(colors);
        this.parts = parts;
        this.sinful = isSinful;
    }

    @Override
    public Pair<Supplier<Aspect>, Supplier<Aspect>> parts() {
        return parts;
    }

    @Override
    public boolean isSinful() {
        return sinful;
    }
}
