package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;

public abstract class AbstractAspect implements Aspect {

    protected final ColorRange colors;
    protected String descriptionId;

    protected AbstractAspect(int... colors) {
        this(new ColorRange(colors));
    }

    protected AbstractAspect(ColorRange colors) {
        this.colors = colors;
    }

    @Override
    public Component getDescription() {
        return Component.translatable(this.getDescriptionId());
    }

    @Override
    public String getDescriptionId() {
        if (this.descriptionId == null) {
            this.descriptionId = Util.makeDescriptionId("aspect", AspectApiImpl.INSTANCE.getKey(this));
        }

        return this.descriptionId;
    }

    @Override
    public ColorRange colors() {
        return colors;
    }
}
