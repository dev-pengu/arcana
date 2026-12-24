package io.pengudev.arcana.wand;

import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A bonus effect a {@linkplain Core core} or {@linkplain Cap cap} gives every casting device built from it,
 * e.g. slowly regenerating a primal's vis or drawing from nodes faster. Give a part its effects with
 * {@link Core#withEffects} or {@link Cap#withEffects}. A device has the effects of its core and its cap.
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
