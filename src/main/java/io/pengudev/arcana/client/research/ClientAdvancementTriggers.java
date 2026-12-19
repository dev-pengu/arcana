package io.pengudev.arcana.client.research;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientAdvancementTriggers {

    private static volatile Set<ResourceLocation> done = Set.of();

    public static boolean isDone(ResourceLocation advancement) {
        return done.contains(advancement);
    }

    public static void set(Collection<ResourceLocation> advancements) {
        done = Set.copyOf(advancements);
    }
}
