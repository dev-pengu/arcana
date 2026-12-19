package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectTextures;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.module.AspectAPI;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** Implementation of the aspect API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectApiImpl implements AspectAPI {

    public static final AspectApiImpl INSTANCE = new AspectApiImpl();

    @Override
    public @Nullable Aspect get(ResourceLocation id) {
        return ArcanaRegistries.ASPECTS.get(id);
    }

    @Override
    public @Nullable ResourceLocation getKey(Aspect aspect) {
        return ArcanaRegistries.ASPECTS.getKey(aspect);
    }

    /** The textures of each registered aspect. Aspects are singletons, compared by identity. */
    private static final Map<Aspect, AspectTextures> TEXTURES = new ConcurrentHashMap<>();

    @Override
    public @Nullable AspectTextures getTextures(Aspect aspect) {
        return TEXTURES.get(aspect);
    }

    @Override
    public <T extends Aspect> T register(ResourceLocation id, T aspect, AspectTextures textures) {
        Objects.requireNonNull(textures, "textures");
        T registered = ArcanaRegistries.ASPECTS.register(id, aspect);
        TEXTURES.put(registered, textures);
        return registered;
    }

    @Override
    public Iterable<Aspect> getWithoutPrimalsOrSins() {
        return ArcanaRegistries.ASPECTS.values().stream()
                .filter(
                        aspect -> {
                            if (aspect instanceof PrimalAspect) return false;
                            return !(aspect instanceof CombinationAspect combinationAspect) ||
                                    !combinationAspect.isSinful();
                        })
                .toList();
    }

    @Override
    public Iterable<Aspect> getWithoutEmpty() {
        return ArcanaRegistries.ASPECTS.values().stream()
                .filter(aspect -> aspect != ArcanaAspects.EMPTY && aspect != ArcanaAspects.DUMMY)
                .toList();
    }

    @Override
    public Aspect getCompoundFromParts(Aspect aspect1, Aspect aspect2) {
        return ArcanaRegistries.ASPECTS.values().stream()
                .filter(aspect -> {
                    if (aspect instanceof CombinationAspect combinationAspect) {
                        if (combinationAspect.parts().first().get().equals(aspect1) &&
                                combinationAspect.parts().second().get().equals(aspect2)) {
                            return true;
                        }
                        if (combinationAspect.parts().first().get().equals(aspect2) &&
                                combinationAspect.parts().second().get().equals(aspect1)) {
                            return true;
                        }
                    }
                    return false;
                }).findFirst()
                .orElse(ArcanaAspects.EMPTY);
    }

    @Override
    public AspectList getAspectsForStack(ItemStack stack) {
        return ItemAspects.get(stack);
    }
}
