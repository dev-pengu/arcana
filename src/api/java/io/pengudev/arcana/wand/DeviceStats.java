package io.pengudev.arcana.wand;

/**
 * The stats of a casting device, worked out from its {@linkplain DeviceType type}, {@linkplain Core core}
 * and {@linkplain Cap cap}. The core and cap's stats are added together, then scaled by the type's
 * multipliers and rounded down.
 *
 * @param visCapacity how much vis of each primal aspect the device can hold
 * @param complexity  how complex a spell the device can cast, from the cap
 * @param difficulty  how difficult a spell the device can cast, from the core
 */
public record DeviceStats(int visCapacity, int complexity, int difficulty) {

    /** Returns the stats of a device of the type built from the core and cap. */
    public static DeviceStats of(DeviceType type, Core core, Cap cap) {
        return new DeviceStats(
                (int) ((core.visStorage() + cap.visStorage()) * type.visMultiplier()),
                (int) (cap.complexity() * type.complexityMultiplier()),
                (int) (core.difficulty() * type.difficultyMultiplier()));
    }
}
