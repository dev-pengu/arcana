package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaRegistry.RLKeyed;
import io.pengudev.arcana.common.research.page.EntryPageType;

public class ArcanaRegistries {

    /** Ordered, so aspects are listed primals first, then each tier of combinations. */
    public static final ArcanaRegistry.RLKeyed<Aspect> ASPECTS = new RLKeyed<>(Constants.resource("aspects"), true);

    /** Readers for arcanum page types, keyed by the {@code "type"} in a page's JSON. */
    public static final ArcanaRegistry.RLKeyed<EntryPageType> PAGE_TYPES = new RLKeyed<>(
            Constants.resource("arcanum_page_types"));

    public static void init() {}
}
