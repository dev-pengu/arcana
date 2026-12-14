package io.pengudev.arcana.aspect;

import io.pengudev.arcana.ArcanaAPI;
import net.minecraft.resources.ResourceLocation;

public interface PrimalAspect extends Aspect {

  default ResourceLocation visMeterTexture() {
    return ResourceLocation.fromNamespaceAndPath(
        ArcanaAPI.MOD_ID, "textures/gui/hud/wand/vis/" + name() + ".png");
  }
}
