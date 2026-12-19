package io.pengudev.arcana.research.arcanum;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;

/**
 * One page of a {@link ResearchEntry}. Pages are read from the entry's {@code "pages"} array, and the
 * page's {@code "type"} picks how it is read and shown.
 *
 * @see TextEntryPage
 * @see RecipeEntryPage
 * @see SummaryEntryPage
 * @see ImageEntryPage
 * @see EntityEntryPage
 * @see MultiblockEntryPage
 */
public interface EntryPage {

    /**
     * Returns this page's type, e.g. {@code arcana:text} or {@code arcana:recipe}: the
     * {@code "type"} in its JSON.
     */
    ResourceLocation type();

    /**
     * Returns the name other pages can use to link to this page, or an empty string if it has none.
     * Unique within its entry.
     */
    String anchor();

    /**
     * Writes this page in the format of the entry's {@code "pages"} array, including its
     * {@code "type"}, so that reading it back gives an equal page.
     */
    JsonObject serialize();
}
