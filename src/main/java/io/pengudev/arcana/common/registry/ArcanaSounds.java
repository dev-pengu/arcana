package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.common.util.ForgeSoundType;

import com.tterrag.registrate.util.entry.RegistryEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaSounds {

    public static final RegistryEntry<SoundEvent> NODE_AMBIENT = sound("arcananodes");
    public static final RegistryEntry<SoundEvent> NODE_AMBIENT_NEGATIVE = sound("arcananodesnegative");
    /** The hum of hungry nodes. */
    public static final RegistryEntry<SoundEvent> NODE_AMBIENT_HUNGRY = sound("arcana_hunger_node");

    public static final RegistryEntry<SoundEvent> JAR_BREAK = sound("jar_break");
    public static final RegistryEntry<SoundEvent> JAR_STEP = sound("jar_step");
    public static final RegistryEntry<SoundEvent> JAR_PLACE = sound("jar_place");
    public static final RegistryEntry<SoundEvent> PHIAL_CORKPOP = sound("phial_corkpop");

    /** Essentia jars: glass with their own break, step and place sounds. */
    public static final SoundType JAR = new ForgeSoundType(1.0F, 1.0F, JAR_BREAK, JAR_STEP, JAR_PLACE, JAR_STEP,
            JAR_STEP);

    private static RegistryEntry<SoundEvent> sound(String name) {
        return REGISTRATE.simple(name, Registries.SOUND_EVENT,
                () -> SoundEvent.createVariableRangeEvent(Constants.resource(name)));
    }

    public static void init() {}
}
