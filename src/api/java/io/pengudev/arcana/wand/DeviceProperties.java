package io.pengudev.arcana.wand;

import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.vis.VisDiscount;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    /** How much less vis the device spends, on arcane crafting and anything else. */
    public static final DeviceProperty<VisDiscount> VIS_DISCOUNT = discount(id("vis_discount"));

    /** How much less vis the device spends on arcane crafting, on top of {@link #VIS_DISCOUNT}. */
    public static final DeviceProperty<VisDiscount> CRAFTING_VIS_DISCOUNT = discount(id("crafting_vis_discount"));

    private static final Map<ResourceLocation, DeviceProperty<VisDiscount>> PRIMAL_DISCOUNTS = new ConcurrentHashMap<>();

    private DeviceProperties() {}

    /**
     * How much less of one primal the device spends, on arcane crafting and anything else, on top of
     * {@link #VIS_DISCOUNT}; e.g. {@code arcana:fire_vis_discount}. The same primal always gives the same property.
     */
    public static DeviceProperty<VisDiscount> primalDiscount(PrimalAspect primal) {
        return PRIMAL_DISCOUNTS.computeIfAbsent(primal.id(),
                id -> discount(new ResourceLocation(id.getNamespace(), id.getPath() + "_vis_discount")));
    }

    /** A discount: none, and each effect's discount combined as {@link VisDiscount#and} does. */
    private static DeviceProperty<VisDiscount> discount(ResourceLocation id) {
        return new DeviceProperty<>(id, VisDiscount.NONE, VisDiscount::and);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("arcana", path);
    }
}
