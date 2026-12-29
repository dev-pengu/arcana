package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import java.util.Set;

/**
 * Something essentia moves in and out of, in whole units, through one side: a jar's top, or an essentia pipe. Get
 * one from a block entity with the {@link #CAPABILITY} capability, asking for the side it's reached through:
 *
 * <pre>{@code
 * blockEntity.getCapability(EssentiaHandler.CAPABILITY, Direction.UP)
 *         .ifPresent(essentia -> essentia.insert(ArcanaAspects.FIRE, 4, false));
 * }</pre>
 *
 * <p>
 * A side that takes or gives no essentia has no handler. Calls are server only; on the client nothing moves and
 * they return 0.
 */
public interface EssentiaHandler {

    /** The capability of things essentia moves in and out of, such as jars and essentia pipes. */
    Capability<EssentiaHandler> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    /** Returns the aspects there are to take out now; empty if there are none. */
    Set<Aspect> getAspects();

    /**
     * Puts essentia in.
     *
     * @param aspect   the aspect to put in
     * @param amount   how many units to put in
     * @param simulate {@code true} to only work out how much would go in
     * @return how many units went in, or would have
     */
    int insert(Aspect aspect, int amount, boolean simulate);

    /**
     * Takes essentia out.
     *
     * @param aspect   the aspect to take
     * @param amount   how many units to take
     * @param simulate {@code true} to only work out how much would come out
     * @return how many units came out, or would have
     */
    int extract(Aspect aspect, int amount, boolean simulate);
}
