package io.pengudev.arcana.aspect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.pengudev.arcana.ArcanaAPI;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public interface Aspect {

  /** Serializes an aspect as its registry id, e.g. {@code "arcana:ignis"}. */
  Codec<Aspect> CODEC = ResourceLocation.CODEC.flatXmap(
      id -> {
        Aspect aspect = ArcanaAPI.get().aspect().get(id);
        return aspect != null
            ? DataResult.success(aspect)
            : DataResult.error(() -> "Unknown aspect: " + id);
      },
      aspect -> {
        ResourceLocation id = ArcanaAPI.get().aspect().getKey(aspect);
        return id != null
            ? DataResult.success(id)
            : DataResult.error(() -> "Unregistered aspect: " + aspect);
      });

  Aspect EMPTY = new Aspect() {

    @Override
    public Component getDescription() {
      return Component.empty();
    }

    @Override
    public String getDescriptionId() {
      return "arcana.aspect.empty";
    }

    @Override
    public ColorRange colors() {
      return null;
    }
  };

  Component getDescription();

  String getDescriptionId();

  /**  */
  ColorRange colors();

}
