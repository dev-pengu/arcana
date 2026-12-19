package io.pengudev.arcana.research.arcanum;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * A page showing an entity, turning slowly, with an optional title and text. Its type is
 * {@code arcana:entity}.
 */
public interface EntityEntryPage extends EntryPage {

    /**
     * Returns the title shown above the entity, or {@code null} to use the entity's name.
     */
    @Nullable
    ArcanumText title();

    /**
     * Returns the entity type's id, e.g. {@code minecraft:blaze}. It isn't checked when the page
     * loads, so it may not exist.
     */
    ResourceLocation entity();

    /**
     * Returns NBT, as SNBT, applied to the entity before it is drawn, e.g. to give a villager a
     * profession; empty for none.
     */
    String nbt();

    /** Returns how much bigger or smaller than fitting its box to draw the entity; 1 fits it. */
    float scale();

    /** Returns the height of the entity's box, in pixels. */
    int height();

    /** Returns whether the entity turns slowly, rather than standing facing the reader. */
    boolean rotate();

    /** Returns the text shown under the entity, or {@code null} if it has none. */
    @Nullable
    ArcanumText text();
}
