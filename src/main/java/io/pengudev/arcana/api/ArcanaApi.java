package io.pengudev.arcana.api;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.api.registry.EssenceRegistry;
import lombok.Getter;
import org.jetbrains.annotations.ApiStatus;

public class ArcanaApi {
  public static ArcanaMod instance;
  public static InternalMethodHandler internalMethodHandler = new InternalMethodHandler.NoOpInternalMethodHandler();
}
