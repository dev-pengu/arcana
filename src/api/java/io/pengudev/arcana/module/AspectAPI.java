package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.Aspect;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * API module for registering and interacting with aspects
 */
public interface AspectAPI {

  @Nullable Aspect get(ResourceLocation id);

  @Nullable ResourceLocation getKey(Aspect aspect);

  <T extends Aspect> T register(ResourceLocation id, T aspect);

  Iterable<Aspect> getWithoutPrimalsOrSins();

  Iterable<Aspect> getWithoutEmpty();

  Aspect getCompoundFromParts(Aspect aspect1, Aspect aspect2);
}
