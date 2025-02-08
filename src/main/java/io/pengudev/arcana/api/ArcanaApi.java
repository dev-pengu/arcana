package io.pengudev.arcana.api;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.api.registry.EssenceRegistry;
import lombok.Getter;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

public class ArcanaApi {
  static String ID = "arcana";
  static String Name = "Arcana";
  public static ArcanaMod instance;
  public static InternalMethodHandler internalMethodHandler = new InternalMethodHandler.NoOpInternalMethodHandler();

  public static ResourceLocation arcanaRl(String path) {
    return new ResourceLocation(ID, path);
  }
}
