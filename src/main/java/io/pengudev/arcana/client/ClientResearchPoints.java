package io.pengudev.arcana.client;

import io.pengudev.arcana.common.research.ResearchPoints;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * The local player's research points, as the server last sent them. Uses no client-only classes,
 * so common code can read it.
 *
 * <p>
 * Changed only on the client's main thread. Readers get a snapshot that is replaced, never changed,
 * so they can read it from any thread.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientResearchPoints {

    private static final ResearchPoints points = new ResearchPoints();
    private static volatile Map<ResourceLocation, Integer> snapshot = Map.of();

    public static Map<ResourceLocation, Integer> points() {
        return snapshot;
    }

    public static void apply(Map<ResourceLocation, Integer> changed, boolean replace) {
        if (replace) {
            points.setAll(changed);
        } else {
            changed.forEach(points::set);
        }
        snapshot = Map.copyOf(points.all());
    }
}
