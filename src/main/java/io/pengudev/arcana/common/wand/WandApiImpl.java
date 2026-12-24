package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.module.WandAPI;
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

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/** Implementation of the wand API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WandApiImpl implements WandAPI {

    public static final WandApiImpl INSTANCE = new WandApiImpl();

    @Override
    public @Nullable Cap getCap(ResourceLocation id) {
        return ArcanaWandParts.cap(id);
    }

    @Override
    public Collection<Cap> caps() {
        return ArcanaWandParts.caps();
    }

    @Override
    public @Nullable Core getCore(ResourceLocation id) {
        return ArcanaWandParts.core(id);
    }

    @Override
    public Collection<Core> cores() {
        return ArcanaWandParts.cores();
    }

    @Override
    public @Nullable Focus getFocus(ResourceLocation id) {
        return ArcanaWandParts.focus(id);
    }

    @Override
    public Collection<Focus> foci() {
        return ArcanaWandParts.foci();
    }

    @Override
    public @Nullable Cap getCap(ItemStack device) {
        return DeviceData.cap(device);
    }

    @Override
    public @Nullable Core getCore(ItemStack device) {
        return DeviceData.core(device);
    }

    @Override
    public @Nullable Focus getFocus(ItemStack device) {
        return DeviceData.focus(device);
    }

    @Override
    public @Nullable DeviceStats getStats(ItemStack device) {
        return DeviceData.stats(device);
    }

    @Override
    public List<DeviceEffect> getEffects(ItemStack device, @Nullable Player holder) {
        return List.copyOf(DeviceEffects.of(device, holder));
    }

    @Override
    public @Nullable DeviceEffect getEffect(ResourceLocation id) {
        return ArcanaWandParts.effect(id);
    }

    @Override
    public Collection<DeviceEffect> effects() {
        return ArcanaWandParts.effects();
    }

    @Override
    public <T> T getProperty(ItemStack device, @Nullable Player holder, DeviceProperty<T> property) {
        return DeviceEffects.get(device, holder, property);
    }

    @Override
    public ItemStack createDevice(MagicDevice device, Core core, Cap cap) {
        return DeviceData.create(device, core, cap);
    }

    @Override
    public void setFocus(ItemStack device, @Nullable Focus focus) {
        DeviceData.setFocus(device, focus);
    }
}
