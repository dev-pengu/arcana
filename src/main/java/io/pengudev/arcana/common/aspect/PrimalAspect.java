package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.taint.GooForm;

public class PrimalAspect extends AbstractAspect implements io.pengudev.arcana.aspect.PrimalAspect {

    private final GooForm gooForm;

    public PrimalAspect(int... colors) {
        this(new ColorRange(colors));
    }

    public PrimalAspect(ColorRange colors) {
        this(colors, GooForm.GAS);
    }

    public PrimalAspect(ColorRange colors, GooForm gooForm) {
        super(colors);
        this.gooForm = gooForm;
    }

    @Override
    public GooForm gooForm() {
        return gooForm;
    }
}
