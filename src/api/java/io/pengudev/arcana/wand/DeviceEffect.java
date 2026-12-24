package io.pengudev.arcana.wand;

import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * A bonus effect a casting device has, e.g. slowly regenerating a primal's vis or drawing from nodes faster.
 * Effects come from two places:
 * <ul>
 * <li>the device's {@linkplain Core core} and {@linkplain Cap cap}: give a part its effects with
 * {@link Core#withEffects} or {@link Cap#withEffects};</li>
 * <li>the knowledge its holder has unlocked: a knowledge file lists the effects it grants as
 * {@linkplain io.pengudev.arcana.research.KnowledgeUnlock#DEVICE_EFFECT device effect unlocks}, by id, so those
 * effects must be {@linkplain io.pengudev.arcana.event.RegisterWandPartsEvent#register(DeviceEffect)
 * registered}.</li>
 * </ul>
 * Each effect applies once, however many places give it, and an effect is dropped while another the device
 * has {@linkplain #replaces() replaces} it.
 *
 * <p>
 * An effect changes values of the device through {@link #modify}, by applying values to
 * {@linkplain DeviceProperty properties}, Arcana's in {@link DeviceProperties} or any mod's own. It acts on its
 * own through hooks such as {@link #inventoryTick}. Both do nothing by default.
 *
 * <pre>{@code
 * 
 * public static final DeviceEffect FAST_DRAW = new DeviceEffect() {
 *
 *     public ResourceLocation id() {
 *         return new ResourceLocation("mymod", "fast_draw");
 *     }
 *
 *     public void modify(DeviceModifiers modifiers, ItemStack device) {
 *         modifiers.apply(DeviceProperties.DRAW_SPEED, 2F);
 *     }
 * };
 * }</pre>
 */
public interface DeviceEffect {

    /** Returns the effect's id, e.g. {@code arcana:fast_draw}. */
    ResourceLocation id();

    /**
     * Returns the translation key of the effect's line in tooltips, e.g. {@code arcana.device_effect.wrench}.
     */
    default String translationKey() {
        return id().getNamespace() + ".device_effect." + id().getPath();
    }

    /**
     * Applies the effect's values to the device's properties. Called whenever a property is read, so values
     * can depend on the device or on config.
     *
     * @param modifiers takes the values
     * @param device    the device's stack
     */
    default void modify(DeviceModifiers modifiers, ItemStack device) {}

    /**
     * Returns the ids of the effects this one replaces: while a device has this effect, those don't apply. An
     * upgrade replaces what it upgrades, e.g. triple node draw speed replaces double.
     */
    default Set<ResourceLocation> replaces() {
        return Set.of();
    }

    /**
     * Called on the server every tick the device is in a player's inventory.
     *
     * @param device the device's stack
     * @param vis    the vis the device holds
     * @param holder the player carrying it
     */
    default void inventoryTick(ItemStack device, VisHandler vis, Player holder) {}

    /**
     * Returns an effect that does nothing yet, for effects whose systems don't exist yet. It still shows in
     * tooltips.
     */
    static DeviceEffect placeholder(ResourceLocation id) {
        return () -> id;
    }
}
