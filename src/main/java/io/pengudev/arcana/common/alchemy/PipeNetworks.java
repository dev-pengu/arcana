package io.pengudev.arcana.common.alchemy;

import net.minecraft.world.level.LevelAccessor;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * A version number for each level's essentia pipes, raised whenever a pipe or vacuum jar is placed, removed or
 * changes state. What's worked out from the pipes' layout (which way each pipe leads to a vacuum jar) is good only
 * while the version it was worked out at still stands. Kept in memory only: a fresh start works everything out again.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PipeNetworks {

    private static final Map<LevelAccessor, long[]> VERSIONS = new WeakHashMap<>();

    /** The level's current pipe layout version. Server only. */
    public static synchronized long version(LevelAccessor level) {
        long[] version = VERSIONS.get(level);
        return version == null ? 0 : version[0];
    }

    /** Marks the level's pipe layout as changed. Does nothing on the client. */
    public static synchronized void changed(LevelAccessor level) {
        if (!level.isClientSide()) {
            VERSIONS.computeIfAbsent(level, key -> new long[1])[0]++;
        }
    }
}
