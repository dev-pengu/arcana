package io.pengudev.arcana.common.block;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public enum TablePart implements StringRepresentable {

    MAIN,
    SIDE;

    public Direction toOther(Direction facing) {
        return this == MAIN ? facing.getClockWise() : facing.getCounterClockWise();
    }

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
