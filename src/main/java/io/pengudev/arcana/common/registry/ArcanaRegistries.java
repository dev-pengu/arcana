package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaRegistry.RLKeyed;
import io.pengudev.arcana.research.KnowledgeTrigger;
import io.pengudev.arcana.research.KnowledgeUnlock;
import io.pengudev.arcana.research.arcanum.EntryPageType;

public class ArcanaRegistries {

    /** Ordered, so aspects are listed primals first, then each tier of combinations. */
    public static final ArcanaRegistry.RLKeyed<Aspect> ASPECTS = new RLKeyed<>(Constants.resource("aspects"), true);

    /** Readers for arcanum page types, keyed by the {@code "type"} in a page's JSON. */
    public static final ArcanaRegistry.RLKeyed<EntryPageType> PAGE_TYPES = new RLKeyed<>(
            Constants.resource("arcanum_page_types"));

    /** Readers for knowledge trigger types, keyed by the {@code "type"} in a trigger's JSON. */
    public static final ArcanaRegistry.RLKeyed<KnowledgeTrigger.Reader> TRIGGER_TYPES = new RLKeyed<>(
            Constants.resource("knowledge_trigger_types"));

    /** Knowledge unlock types, keyed by the {@code "type"} in an unlock's JSON. */
    public static final ArcanaRegistry.RLKeyed<KnowledgeUnlock.Type> UNLOCK_TYPES = new RLKeyed<>(
            Constants.resource("knowledge_unlock_types"));

    public static void init() {}
}
