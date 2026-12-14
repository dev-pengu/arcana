package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.module.AspectAPI;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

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

  @Override
  public <T extends Aspect> T register(ResourceLocation id, T aspect) {
    return ArcanaRegistries.ASPECTS.register(id, aspect);
  }

  @Override
  public Iterable<Aspect> getWithoutPrimalsOrSins() {
    return ArcanaRegistries.ASPECTS.values().stream()
        .filter(
            aspect -> {
              if (aspect instanceof PrimalAspect) return false;
              return !(aspect instanceof CombinationAspect combinationAspect)
                  || !combinationAspect.isSinful();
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
            if (combinationAspect.parts().first().equals(aspect1) && combinationAspect.parts().second().equals(aspect2)) {
              return true;
            }
            if (combinationAspect.parts().second().equals(aspect2) && combinationAspect.parts().first().equals(aspect1)) {
              return true;
            }
          }
          return false;
        }).findFirst()
        .orElse(ArcanaAspects.EMPTY);
  }
}
