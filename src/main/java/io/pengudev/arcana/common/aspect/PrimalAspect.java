package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.ColorRange;

public class PrimalAspect extends AbstractAspect implements io.pengudev.arcana.aspect.PrimalAspect {

    public PrimalAspect(int... colors) {
        super(new ColorRange(colors));
    }

    public PrimalAspect(ColorRange colors) {
        super(colors);
    }
}
