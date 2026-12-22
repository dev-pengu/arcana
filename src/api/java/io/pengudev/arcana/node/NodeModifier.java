package io.pengudev.arcana.node;

import net.minecraft.util.StringRepresentable;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * How strong an {@link AuraNode} is. Most nodes are {@link #NORMAL}. The modifier scales how much vis the
 * node holds of each aspect and how quickly it regenerates:
 *
 * <ul>
 * <li>{@link #BRIGHT}: holds half again as much and regenerates twice as fast.</li>
 * <li>{@link #NORMAL}: no change.</li>
 * <li>{@link #PALE}: holds three quarters as much and regenerates at half speed.</li>
 * <li>{@link #FADING}: holds half as much and never regenerates. What is taken from it is gone.</li>
 * </ul>
 */
public enum NodeModifier implements StringRepresentable {

    BRIGHT(1.5F, 2F),
    NORMAL(1F, 1F),
    PALE(0.75F, 0.5F),
    FADING(0.5F, 0F);

    /** Reads and writes a modifier as its lowercase name, e.g. {@code "bright"}. */
    public static final StringRepresentable.EnumCodec<NodeModifier> CODEC = StringRepresentable.fromEnum(
            NodeModifier::values);

    private final float capacityMultiplier;
    private final float regenMultiplier;

    /**
     * @param capacityMultiplier scales the maximum vis a new node has of each aspect
     * @param regenMultiplier    scales how quickly the node regenerates; 0 means it never does
     */
    NodeModifier(float capacityMultiplier, float regenMultiplier) {
        this.capacityMultiplier = capacityMultiplier;
        this.regenMultiplier = regenMultiplier;
    }

    /** Returns how much this scales the maximum vis a new node has of each aspect. */
    public float capacityMultiplier() {
        return capacityMultiplier;
    }

    /** Returns how much this scales how quickly the node regenerates; 0 means it never does. */
    public float regenMultiplier() {
        return regenMultiplier;
    }

    /** Returns the translation key of the modifier's name, e.g. {@code arcana.node.modifier.bright}. */
    public String translationKey() {
        return "arcana.node.modifier." + getSerializedName();
    }

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
