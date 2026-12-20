package io.pengudev.arcana.wand;

/**
 * A kind of casting device. Every casting device is built from the same parts, a {@linkplain Core core}
 * and {@linkplain Cap caps}; its type decides how many of them it takes, what it can be used for and
 * how its stats are scaled from the stats of its parts.
 *
 * <ul>
 * <li>{@link #WAND}: the all-rounder. It has its parts' stats unchanged and can both craft and cast.</li>
 * <li>{@link #STAFF}: spell focused. It holds 2.5 times the vis but can't be used for arcane crafting.</li>
 * <li>{@link #SCEPTER}: crafting focused. It holds 1.5 times the vis but can't cast spells or hold a
 * focus, so its complexity and difficulty are 0.</li>
 * </ul>
 *
 * @param name                 the device's name, e.g. {@code "wand"}, used in translation keys
 * @param caps                 how many caps go into the device
 * @param coreSize             how many wand cores its core is made from: 1 for a wand core, 2 for a
 *                             staff core, 3 for a gauntlet core
 * @param visMultiplier        scales the vis capacity of the core and cap
 * @param complexityMultiplier scales the complexity of the cap
 * @param difficultyMultiplier scales the difficulty of the core
 * @param canCraft             whether the device can be used in the arcane workbench
 * @param canCastSpells        whether the device can cast spells
 * @param canHoldFocus         whether a focus can be put on the device
 */
public record DeviceType(String name, int caps, int coreSize,
                         float visMultiplier, float complexityMultiplier, float difficultyMultiplier,
                         boolean canCraft, boolean canCastSpells, boolean canHoldFocus) {

    /** Two caps on one wand core. */
    public static final DeviceType WAND = new DeviceType("wand", 2, 1, 1f, 1f, 1f, true, true, true);

    /** Two caps on a staff core, made from two wand cores. */
    public static final DeviceType STAFF = new DeviceType("staff", 2, 2, 2.5f, 1f, 1f, false, true, true);

    /** Three caps on one wand core. */
    public static final DeviceType SCEPTER = new DeviceType("scepter", 3, 1, 1.5f, 0f, 0f, true, false, false);

    public DeviceType {
        if (caps < 1) {
            throw new IllegalArgumentException("A device needs at least one cap, got " + caps);
        }
        if (coreSize < 1) {
            throw new IllegalArgumentException("A device's core needs at least one wand core, got " + coreSize);
        }
        if (visMultiplier < 0 || complexityMultiplier < 0 || difficultyMultiplier < 0) {
            throw new IllegalArgumentException("Device multipliers can't be negative");
        }
    }

    /** Returns the translation key of the device's name, e.g. {@code arcana.device.wand}. */
    public String translationKey() {
        return "arcana.device." + name;
    }

    /** Returns the stats of a device of this type built from the core and cap. */
    public DeviceStats stats(Core core, Cap cap) {
        return DeviceStats.of(this, core, cap);
    }
}
