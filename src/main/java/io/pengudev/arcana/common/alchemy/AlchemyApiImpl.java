package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.alchemy.EssentiaJar;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.module.AlchemyAPI;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/** Implementation of the alchemy API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AlchemyApiImpl implements AlchemyAPI {

    public static final AlchemyApiImpl INSTANCE = new AlchemyApiImpl();

    @Override
    public @Nullable Crucible getCrucible(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible ? crucible : null;
    }

    @Override
    public @Nullable EssentiaJar getJar(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof JarBlockEntity jar ? jar : null;
    }
}
