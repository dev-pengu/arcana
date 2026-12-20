package io.pengudev.arcana.wand;

/**
 * Implemented by the item of every casting device: wands, staffs, scepters, gauntlets and any an addon
 * adds. What the device can be used for comes from its {@linkplain #deviceType() type}.
 */
public interface MagicDevice {

    /** Returns what kind of casting device this is. */
    DeviceType deviceType();

    /** Returns whether this device can be used in the arcane workbench. */
    default boolean canCraft() {
        return deviceType().canCraft();
    }

    /** Returns whether this device can cast spells. */
    default boolean canCastSpells() {
        return deviceType().canCastSpells();
    }

    /** Returns whether a focus can be put on this device. */
    default boolean canHoldFocus() {
        return deviceType().canHoldFocus();
    }
}
