package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeUnlock;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceModifiers;
import io.pengudev.arcana.wand.DeviceProperty;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DeviceEffects {

    public static List<DeviceEffect> of(ItemStack device) {
        return of(device, null);
    }

    /**
     * The device's effects in the holder's hands: its core's, its cap's, then those of the knowledge the holder has
     * unlocked. Each effect is kept once, and effects another one replaces are dropped.
     */
    public static List<DeviceEffect> of(ItemStack device, @Nullable Player holder) {
        Core core = DeviceData.core(device);
        Cap cap = DeviceData.cap(device);
        if (core == null && cap == null) {
            return List.of();
        }
        Map<ResourceLocation, DeviceEffect> effects = new LinkedHashMap<>();
        if (core != null) {
            core.effects().forEach(effect -> effects.putIfAbsent(effect.id(), effect));
        }
        if (cap != null) {
            cap.effects().forEach(effect -> effects.putIfAbsent(effect.id(), effect));
        }
        if (holder != null) {
            for (Knowledge knowledge : ArcanaAPI.get().knowledge().getUnlocked(holder)) {
                for (ResourceLocation id : knowledge.unlocks(KnowledgeUnlock.DEVICE_EFFECT)) {
                    DeviceEffect effect = ArcanaWandParts.effect(id);
                    if (effect != null) {
                        effects.putIfAbsent(id, effect);
                    }
                }
            }
        }
        Set<ResourceLocation> replaced = new HashSet<>();
        effects.values().forEach(effect -> replaced.addAll(effect.replaces()));
        List<DeviceEffect> kept = new ArrayList<>(effects.size());
        for (DeviceEffect effect : effects.values()) {
            if (!replaced.contains(effect.id())) {
                kept.add(effect);
            }
        }
        return kept;
    }

    public static <T> T get(ItemStack device, DeviceProperty<T> property) {
        return get(device, null, property);
    }

    public static <T> T get(ItemStack device, @Nullable Player holder, DeviceProperty<T> property) {
        return resolve(device, of(device, holder), property);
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
