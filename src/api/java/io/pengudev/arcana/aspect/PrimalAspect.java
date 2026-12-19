package io.pengudev.arcana.aspect;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * A basic aspect that is not made from any others: air, chaos, earth, fire, order and water.
 * Every {@link CombinationAspect} can be traced back to primal aspects.
 */
public interface PrimalAspect extends Aspect {

    /**
     * Returns the texture of this aspect's bar in the wand's vis meter, as given in its
     * {@linkplain AspectTextures#visMeter() textures} when it was registered, e.g.
     * {@code arcana:textures/gui/hud/wand/vis/fire.png} for fire.
     *
     * @return the texture location, or {@code null} if the aspect is not registered or was
     *         registered without one
     */
    default @Nullable ResourceLocation visMeterTexture() {
        AspectTextures textures = textures();
        return textures == null ? null : textures.visMeter();
    }
}
