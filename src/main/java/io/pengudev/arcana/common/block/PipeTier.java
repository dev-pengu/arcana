package io.pengudev.arcana.common.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/**
 * Which essentia pipe system a pipe belongs to. Pipes of different tiers never join. Valves and conduits are shared:
 * they belong to the tier of the first pipe they join, held in their {@link #PROPERTY tier} block state, and
 * {@link #NONE} until then.
 */
public enum PipeTier implements StringRepresentable {

    /** Not yet joined to either system; joins anything. */
    NONE,
    /** Packets moving a block at a time, pushed by pumps. */
    BASIC,
    /** Instant transfers worked out from the whole network. */
    ADVANCED;

    public static final EnumProperty<PipeTier> PROPERTY = EnumProperty.create("tier", PipeTier.class);

    public boolean joins(PipeTier other) {
        return this == NONE || other == NONE || this == other;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
