package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.common.registry.ArcanaRegistry.SortComparator;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Aspects as menu button numbers, for screens that send a chosen aspect to the server: every aspect but the empty
 * one, sorted by id, so the client and the server number them the same. The aspect registry filters and sorts them
 * once and caches them under {@link #CACHE_KEY}, so this can only be used once the registry is frozen.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectButtons {

    private static final String CACHE_KEY = "aspect_buttons";
    private static final SortComparator<ResourceLocation, Aspect> BY_ID = SortComparator
            .value(Comparator.comparing(aspect -> String.valueOf(aspect.id())));

    public static List<Aspect> all() {
        return ArcanaRegistries.ASPECTS.sortedValues(BY_ID,
                (id, aspect) -> aspect != ArcanaAspects.EMPTY && aspect != ArcanaAspects.DUMMY, CACHE_KEY);
    }

    public static int indexOf(Aspect aspect) {
        return all().indexOf(aspect);
    }

    public static @Nullable Aspect byIndex(int index) {
        List<Aspect> all = all();
        return index >= 0 && index < all.size() ? all.get(index) : null;
    }
}
