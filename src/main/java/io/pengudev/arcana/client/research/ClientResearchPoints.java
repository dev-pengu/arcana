package io.pengudev.arcana.client.research;

import io.pengudev.arcana.common.research.ResearchPoints;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The local player's research points and discovered aspects, as the server last sent them. Uses no client-only classes,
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
    private static volatile Set<ResourceLocation> discovered = Set.of();

    public static Map<ResourceLocation, Integer> points() {
        return snapshot;
    }

    public static Set<ResourceLocation> discovered() {
        return discovered;
    }

    public static void applyDiscovered(Set<ResourceLocation> changed, boolean replace) {
        Set<ResourceLocation> next = new LinkedHashSet<>(replace ? Set.of() : discovered);
        next.addAll(changed);
        discovered = Set.copyOf(next);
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
