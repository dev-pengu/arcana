package io.pengudev.arcana.wand;

import net.minecraft.resources.ResourceLocation;

/** The {@linkplain DeviceProperty device properties} Arcana reads. */
public final class DeviceProperties {

    /** How many times faster the device draws vis from nodes. */
    public static final DeviceProperty<Float> DRAW_SPEED = DeviceProperty.multiplier(id("draw_speed"));

    /**
     * Scales the chance that draining an aspect of a node to nothing lowers its maximum, while the device draws.
     * Below 1 harms nodes less.
     */
    public static final DeviceProperty<Float> NODE_DAMAGE = DeviceProperty.multiplier(id("node_damage"));

    /**
     * How much of each aspect the device leaves in a node it draws from. Above 0, it never drains an aspect to
     * nothing, so it never harms a node.
     */
    public static final DeviceProperty<Float> NODE_RESERVE = DeviceProperty.max(id("node_reserve"));

    /** Whether sneaking and using the device on a block rotates the block, like a wrench. */
    public static final DeviceProperty<Boolean> WRENCH = DeviceProperty.flag(id("wrench"));

    /** Whether the device always holds as much vis as it can, whatever is taken from it. */
    public static final DeviceProperty<Boolean> INFINITE_VIS = DeviceProperty.flag(id("infinite_vis"));

    /** Whether vis taken from the device is never actually used up. */
    public static final DeviceProperty<Boolean> NO_VIS_DRAIN = DeviceProperty.flag(id("no_vis_drain"));

    private DeviceProperties() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation("arcana", path);
    }
}
