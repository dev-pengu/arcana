package io.pengudev.arcana.common.multiblock;

import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.module.MultiblockAPI;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockMatch;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Optional;

/** Implementation of the multiblock API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MultiblockApiImpl implements MultiblockAPI {

    public static final MultiblockApiImpl INSTANCE = new MultiblockApiImpl();

    @Override
    public @Nullable Multiblock get(ResourceLocation id) {
        return ArcanaMultiblocks.get(id);
    }

    @Override
    public Collection<Multiblock> all() {
        return ArcanaMultiblocks.all();
    }

    @Override
    public Optional<MultiblockMatch> find(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        for (Multiblock multiblock : ArcanaMultiblocks.all()) {
            if (multiblock.uses(state)) {
                Optional<MultiblockMatch> match = multiblock.find(level, pos);
                if (match.isPresent()) {
                    return match;
                }
            }
        }
        return Optional.empty();
    }
}
