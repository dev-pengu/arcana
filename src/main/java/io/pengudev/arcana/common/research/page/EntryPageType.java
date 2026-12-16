package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.research.arcanum.EntryPage;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;

/**
 * Reads one kind of arcanum page from JSON. Registered in
 * {@link io.pengudev.arcana.common.registry.ArcanaRegistries#PAGE_TYPES}, keyed by the {@code "type"}
 * the page's JSON gives.
 */
@FunctionalInterface
public interface EntryPageType {

    /**
     * @param type   this page type's id
     * @param anchor the page's anchor, already read
     * @param json   the page's JSON
     * @throws com.google.gson.JsonParseException if the JSON is invalid
     */
    EntryPage read(ResourceLocation type, String anchor, JsonObject json);
}
