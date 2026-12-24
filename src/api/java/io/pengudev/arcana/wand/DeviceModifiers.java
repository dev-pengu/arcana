package io.pengudev.arcana.wand;

/**
 * Takes the values a {@linkplain DeviceEffect bonus effect} gives a device's {@linkplain DeviceProperty properties}.
 */
public interface DeviceModifiers {

    /** Combines the value into the property, with the property's {@linkplain DeviceProperty#combine() rule}. */
    <T> void apply(DeviceProperty<T> property, T value);

    /** Turns the flag on. */
    default void enable(DeviceProperty<Boolean> flag) {
        apply(flag, true);
    }
}
