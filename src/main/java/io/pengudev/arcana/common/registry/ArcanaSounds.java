package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import com.tterrag.registrate.util.entry.RegistryEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaSounds {

    public static final RegistryEntry<SoundEvent> NODE_AMBIENT = sound("arcananodes");
    public static final RegistryEntry<SoundEvent> NODE_AMBIENT_NEGATIVE = sound("arcananodesnegative");

    private static RegistryEntry<SoundEvent> sound(String name) {
        return REGISTRATE.simple(name, Registries.SOUND_EVENT,
                () -> SoundEvent.createVariableRangeEvent(Constants.resource(name)));
    }

    public static void init() {}
}
