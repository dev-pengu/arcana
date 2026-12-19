package io.pengudev.arcana.corruption;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The kinds of corruption a player can carry. What corruption does goes by the total of all three.
 */
public enum CorruptionType {

    /** Never goes away: only commands can lower it. Forbidden knowledge leaves some of this. */
    PERMANENT(false),
    /** Stays until cleansed. */
    COMMON(true),
    /**
     * Wears off by itself, one point every
     * {@link io.pengudev.arcana.module.CorruptionAPI#TEMPORARY_DECAY_TICKS} ticks, and can be cleansed.
     */
    TEMPORARY(true);

    private final boolean removable;

    CorruptionType(boolean removable) {
        this.removable = removable;
    }

    /** Whether it can be removed, through {@link io.pengudev.arcana.module.CorruptionAPI#remove}. */
    public boolean removable() {
        return removable;
    }

    /** Its name in files and commands, e.g. {@code "permanent"}. */
    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable CorruptionType byName(String name) {
        for (CorruptionType type : values()) {
            if (type.serializedName().equals(name)) {
                return type;
            }
        }
        return null;
    }
}
