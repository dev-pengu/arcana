package io.pengudev.arcana.module;

import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceProperty;
import io.pengudev.arcana.wand.DeviceStats;
import io.pengudev.arcana.wand.Focus;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * API module for casting devices and the parts they are made from, every mod's, registered with
 * {@link io.pengudev.arcana.event.RegisterWandPartsEvent}. Get it from {@code ArcanaAPI.get().wand()}.
 * Until common setup has finished, nothing is registered. Collections are in the order the parts were
 * registered and are read-only views.
 *
 * <p>
 * A device's parts are kept on its stack, which is any stack of an item that implements
 * {@link MagicDevice}. Methods that read a stack return {@code null} for a stack that isn't a device, or
 * whose part isn't registered. The vis a device holds is reached through its
 * {@link io.pengudev.arcana.vis.VisHandler#CAPABILITY} capability.
 */
public interface WandAPI {

    /** Returns the cap with the id, or {@code null} if none is registered with it. */
    @Nullable
    Cap getCap(ResourceLocation id);

    /** Returns every registered cap. */
    Collection<Cap> caps();

    /** Returns the core with the id, or {@code null} if none is registered with it. */
    @Nullable
    Core getCore(ResourceLocation id);

    /** Returns every registered core. */
    Collection<Core> cores();

    /** Returns the focus with the id, or {@code null} if none is registered with it. */
    @Nullable
    Focus getFocus(ResourceLocation id);

    /** Returns every registered focus. */
    Collection<Focus> foci();

    /** Returns the registered device effect with the id, or {@code null} if none is registered with it. */
    @Nullable
    DeviceEffect getEffect(ResourceLocation id);

    /** Returns every registered device effect. */
    Collection<DeviceEffect> effects();

    /** Returns the device's cap. */
    @Nullable
    Cap getCap(ItemStack device);

    /** Returns the device's core. */
    @Nullable
    Core getCore(ItemStack device);

    /** Returns the focus on the device, or {@code null} if it has none. */
    @Nullable
    Focus getFocus(ItemStack device);

    /** Returns the device's stats, or {@code null} if it is missing its core or cap. */
    @Nullable
    DeviceStats getStats(ItemStack device);

    /**
     * Returns the device's bonus effects from its parts: its core's, then its cap's. A stack that isn't a
     * device, or whose parts aren't registered, has none.
     */
    default List<DeviceEffect> getEffects(ItemStack device) {
        return getEffects(device, null);
    }

    /**
     * Returns the device's bonus effects in the holder's hands: its parts', then those granted by the
     * knowledge the holder has unlocked, as {@linkplain io.pengudev.arcana.research.KnowledgeUnlock#DEVICE_EFFECT
     * device effect unlocks}.
     * Each effect is listed once, and effects another one {@linkplain DeviceEffect#replaces() replaces} are
     * left out.
     *
     * @param holder the player using the device, or {@code null} for the parts' effects alone
     */
    List<DeviceEffect> getEffects(ItemStack device, @Nullable Player holder);

    /**
     * Returns the value of the property for the device: its default, combined with every value its parts'
     * effects apply to it.
     */
    default <T> T getProperty(ItemStack device, DeviceProperty<T> property) {
        return getProperty(device, null, property);
    }

    /**
     * Returns the value of the property for the device in the holder's hands, from {@linkplain
     * #getEffects(ItemStack, Player) all its effects}.
     *
     * @param holder the player using the device, or {@code null} for its parts' effects alone
     */
    <T> T getProperty(ItemStack device, @Nullable Player holder, DeviceProperty<T> property);

    /**
     * Makes a device from the core and cap.
     *
     * @param device an item that implements {@link MagicDevice}
     * @throws IllegalArgumentException if the item isn't a device, or the core doesn't
     *                                  {@linkplain Core#accepts(Cap) accept} the cap
     */
    ItemStack createDevice(MagicDevice device, Core core, Cap cap);

    /**
     * Puts the focus on the device, replacing any it had, or takes its focus off if it is {@code null}.
     *
     * @throws IllegalArgumentException if the stack isn't a device, or its type
     *                                  {@linkplain io.pengudev.arcana.wand.DeviceType#canHoldFocus() can't
     *                                  hold a focus}
     */
    void setFocus(ItemStack device, @Nullable Focus focus);
}
