package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.effect.FluxFluEffect;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;

import com.tterrag.registrate.util.entry.RegistryEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaMobEffects {

    public static final RegistryEntry<MobEffect> FLUX_FLU = REGISTRATE.simple("flux_flu", Registries.MOB_EFFECT,
            FluxFluEffect::new);

    public static void init() {}
}
