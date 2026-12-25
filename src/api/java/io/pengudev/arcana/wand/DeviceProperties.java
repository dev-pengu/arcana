package io.pengudev.arcana.wand;

import io.pengudev.arcana.aspect.PrimalAspect;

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

    /** Scales all the vis the device spends, on arcane crafting and anything else. Below 1 is a discount. */
    public static final DeviceProperty<Float> VIS_COST = DeviceProperty.multiplier(id("vis_cost"));

    /** Scales the vis the device spends on arcane crafting, on top of {@link #VIS_COST}. */
    public static final DeviceProperty<Float> CRAFTING_VIS_COST = DeviceProperty.multiplier(id("crafting_vis_cost"));

    private static final Map<ResourceLocation, DeviceProperty<Float>> PRIMAL_COSTS = new ConcurrentHashMap<>();

    private DeviceProperties() {}

    /**
     * Scales the vis of one primal the device spends, on arcane crafting and anything else, on top of
     * {@link #VIS_COST}; e.g. {@code arcana:fire_vis_cost}. The same primal always gives the same property.
     */
    public static DeviceProperty<Float> primalCost(PrimalAspect primal) {
        ResourceLocation aspect = primal.id();
        return PRIMAL_COSTS.computeIfAbsent(aspect, id -> DeviceProperty.multiplier(
                new ResourceLocation(id.getNamespace(), id.getPath() + "_vis_cost")));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("arcana", path);
    }
}
