package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaRegistry.RLKeyed;

public class ArcanaRegistries {

    /** Ordered, so aspects are listed primals first, then each tier of combinations. */
    public static final ArcanaRegistry.RLKeyed<Aspect> ASPECTS = new RLKeyed<>(Constants.resource("aspects"), true);

    public static void init() {}
}
