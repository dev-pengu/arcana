package io.pengudev.arcana.wand;

import net.minecraft.resources.ResourceLocation;

import java.util.function.BinaryOperator;

/**
 * A value of a casting device that its {@linkplain DeviceEffect bonus effects} can change, e.g. how fast it
 * draws from nodes. A device without effects has the property's default value. Each effect that
 * {@linkplain DeviceModifiers#apply applies} a value has it combined with the value so far, starting from
 * the default.
 *
 * <p>
 * Arcana's own properties are in {@link DeviceProperties}. Any mod can make its own, read it with
 * {@link io.pengudev.arcana.module.WandAPI#getProperty} and set it from its own effects. A property is matched
 * by identity, so keep each one in a constant.
 *
 * <pre>{@code
 * 
 * public static final DeviceProperty<Boolean> LIGHTNING_ROD = DeviceProperty
 *         .flag(new ResourceLocation("mymod", "lightning_rod"));
 * }</pre>
 *
 * @param id           the property's id, e.g. {@code arcana:draw_speed}
 * @param defaultValue the value of a device no effect changes
 * @param combine      combines the value so far with a value an effect applies
 */
public record DeviceProperty<T>(ResourceLocation id, T defaultValue, BinaryOperator<T> combine) {

    /** A multiplier: starts at 1, and the values effects apply are multiplied together. */
    public static DeviceProperty<Float> multiplier(ResourceLocation id) {
        return new DeviceProperty<>(id, 1F, (a, b) -> a * b);
    }

    /** An amount: starts at 0, and the values effects apply are added together. */
    public static DeviceProperty<Float> sum(ResourceLocation id) {
        return new DeviceProperty<>(id, 0F, Float::sum);
    }

    /** An amount: starts at 0, and the largest value any effect applies wins. */
    public static DeviceProperty<Float> max(ResourceLocation id) {
        return new DeviceProperty<>(id, 0F, Math::max);
    }

    /** A flag: off, and on if any effect turns it on. */
    public static DeviceProperty<Boolean> flag(ResourceLocation id) {
        return new DeviceProperty<>(id, false, Boolean::logicalOr);
    }

    @Override
    public boolean equals(Object other) {
        return this == other;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }
}
