package io.pengudev.arcana.aspect;

import io.pengudev.arcana.ArcanaAPI;

import net.minecraft.resources.ResourceLocation;

/**
 * A basic aspect that is not made from any others: air, chaos, earth, fire, order and water.
 * Every {@link CombinationAspect} can be traced back to primal aspects.
 */
public interface PrimalAspect extends Aspect {

    /**
     * Returns the texture of this aspect's bar in the wand's vis meter, e.g.
     * {@code arcana:textures/gui/hud/wand/vis/fire.png} for fire. The file name comes from the path of
     * the aspect's registry id.
     *
     * @return the texture location
     * @throws NullPointerException if the aspect is not registered
     */
    default ResourceLocation visMeterTexture() {
        return ResourceLocation.fromNamespaceAndPath(
                ArcanaAPI.MOD_ID, "textures/gui/hud/wand/vis/" + id().getPath() + ".png");
    }
}
