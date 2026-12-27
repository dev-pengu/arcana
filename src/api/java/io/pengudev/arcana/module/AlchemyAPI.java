package io.pengudev.arcana.module;

import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.alchemy.EssentiaJar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

import org.jetbrains.annotations.Nullable;

/**
 * API module for alchemy. Get it from {@code ArcanaAPI.get().alchemy()}.
 *
 * <p>
 * To fill a crucible from an addon, for example from a block that makes water:
 *
 * <pre>{@code
 * Crucible crucible = ArcanaAPI.get().alchemy().getCrucible(level, pos);
 * if (crucible != null && crucible.fill(false)) {
 *     level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
 * }
 * }</pre>
 */
public interface AlchemyAPI {

    /** Returns the crucible at the position, or {@code null} if there is none. */
    @Nullable
    Crucible getCrucible(BlockGetter level, BlockPos pos);

    /** Returns the essentia jar at the position, of any kind, or {@code null} if there is none. */
    @Nullable
    EssentiaJar getJar(BlockGetter level, BlockPos pos);
}
