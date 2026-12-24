package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceModifiers;
import io.pengudev.arcana.wand.DeviceProperty;

import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DeviceEffects {

    public static List<DeviceEffect> of(ItemStack device) {
        Core core = DeviceData.core(device);
        Cap cap = DeviceData.cap(device);
        if (core == null && cap == null) {
            return List.of();
        }
        List<DeviceEffect> effects = new ArrayList<>();
        if (core != null) {
            effects.addAll(core.effects());
        }
        if (cap != null) {
            effects.addAll(cap.effects());
        }
        return effects;
    }

    public static <T> T get(ItemStack device, DeviceProperty<T> property) {
        return resolve(device, of(device), property);
    }

    public static <T> T resolve(ItemStack device, Iterable<DeviceEffect> effects, DeviceProperty<T> property) {
        Resolver<T> resolver = new Resolver<>(property);
        for (DeviceEffect effect : effects) {
            effect.modify(resolver, device);
        }
        return resolver.value;
    }

    private static final class Resolver<T> implements DeviceModifiers {

        private final DeviceProperty<T> property;
        private T value;

        private Resolver(DeviceProperty<T> property) {
            this.property = property;
            this.value = property.defaultValue();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <U> void apply(DeviceProperty<U> applied, U value) {
            if (applied == property) {
                this.value = property.combine().apply(this.value, (T) Objects.requireNonNull(value, "value"));
            }
        }
    }
}
