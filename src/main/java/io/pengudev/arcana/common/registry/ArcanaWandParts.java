package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.event.RegisterWandPartsEvent;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.Focus;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModLoader;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Every mod's casting device parts, registered through {@link RegisterWandPartsEvent}, Arcana's included.
 * Nothing can be registered after the event.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaWandParts {

    private static final Map<ResourceLocation, Cap> CAPS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Core> CORES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Focus> FOCI = new LinkedHashMap<>();
    private static final Map<ResourceLocation, DeviceEffect> EFFECTS = new LinkedHashMap<>();
    private static boolean frozen;

    /** Lets every mod register its parts, then allows no more. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterWandPartsEvent(
                cap -> add(CAPS, cap, Cap::id, "Cap"),
                core -> add(CORES, core, Core::id, "Core"),
                focus -> add(FOCI, focus, Focus::id, "Focus"),
                effect -> add(EFFECTS, effect, DeviceEffect::id, "Device effect")));
        frozen = true;
    }

    private static <T> void add(Map<ResourceLocation, T> map, T part, Function<T, ResourceLocation> id, String kind) {
        if (frozen) {
            throw new IllegalStateException("Wand parts can only be registered during RegisterWandPartsEvent");
        }
        if (map.putIfAbsent(id.apply(part), part) != null) {
            throw new IllegalStateException(kind + " " + id.apply(part) + " is already registered");
        }
    }

    public static @Nullable Cap cap(ResourceLocation id) {
        return CAPS.get(id);
    }

    public static Collection<Cap> caps() {
        return Collections.unmodifiableCollection(CAPS.values());
    }

    public static @Nullable Core core(ResourceLocation id) {
        return CORES.get(id);
    }

    public static Collection<Core> cores() {
        return Collections.unmodifiableCollection(CORES.values());
    }

    public static @Nullable Focus focus(ResourceLocation id) {
        return FOCI.get(id);
    }

    public static Collection<Focus> foci() {
        return Collections.unmodifiableCollection(FOCI.values());
    }

    public static @Nullable DeviceEffect effect(ResourceLocation id) {
        return EFFECTS.get(id);
    }

    public static Collection<DeviceEffect> effects() {
        return Collections.unmodifiableCollection(EFFECTS.values());
    }

    /** Returns whether registration has finished, so lookups are complete. */
    public static boolean isFrozen() {
        return frozen;
    }
}
