package io.pengudev.arcana.module;

import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockMatch;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Optional;

/**
 * API module for {@linkplain Multiblock multiblocks}, every mod's, registered with
 * {@link io.pengudev.arcana.event.RegisterMultiblocksEvent}. Get it from
 * {@code ArcanaAPI.get().multiblocks()}. Until common setup has finished, nothing is registered.
 */
public interface MultiblockAPI {

    /** Returns the multiblock with the id, or {@code null} if none is registered with it. */
    @Nullable
    Multiblock get(ResourceLocation id);

    /** Returns every registered multiblock, in the order they were registered, as a read-only view. */
    Collection<Multiblock> all();

    /**
     * Finds a complete multiblock built around the block, the first registered that the block
     * belongs to, in any rotation. Empty if there is none.
     */
    Optional<MultiblockMatch> find(Level level, BlockPos pos);
}
