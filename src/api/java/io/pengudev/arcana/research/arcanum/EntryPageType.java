package io.pengudev.arcana.research.arcanum;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;

/**
 * Reads one kind of arcanum page from JSON. Each page type is registered under the id its pages give
 * as their {@code "type"}, with {@link io.pengudev.arcana.event.RegisterEntryPageTypesEvent}.
 */
@FunctionalInterface
public interface EntryPageType {

    /**
     * Reads a page of this type.
     *
     * @param type   this page type's id
     * @param anchor the page's anchor, already read
     * @param json   the page's JSON
     * @throws com.google.gson.JsonParseException if the JSON is invalid
     */
    EntryPage read(ResourceLocation type, String anchor, JsonObject json);
}
