package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaDamageTypes {

    public static final ResourceKey<DamageType> HUNGRY_NODE = ResourceKey.create(Registries.DAMAGE_TYPE,
            Constants.resource("hungry_node"));

    public static void bootstrap(BootstapContext<DamageType> context) {
        context.register(HUNGRY_NODE, new DamageType(Constants.MOD_ID + ".hungry_node", 0.1F));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }
}
