package io.pengudev.arcana.research.arcanum;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * A page showing a picture, a region of a texture drawn at its own size or scaled, with an optional
 * title and text. Its type is {@code arcana:image}. The picture, as drawn, fits in a page's writing
 * area, 105 by 145 pixels.
 */
public interface ImageEntryPage extends EntryPage {

    /** Returns the title shown above the picture, or {@code null} if it has none. */
    @Nullable
    ArcanumText title();

    /** Returns the texture, e.g. {@code arcana:textures/research/elements_diagram.png}. */
    ResourceLocation image();

    /** Returns the left of the picture in the texture. */
    int u();

    /** Returns the top of the picture in the texture. */
    int v();

    /** Returns the picture's width. */
    int width();

    /** Returns the picture's height. */
    int height();

    /** Returns the whole texture's width. */
    int textureWidth();

    /** Returns the whole texture's height. */
    int textureHeight();

    /** Returns how much bigger or smaller than its own size the picture is drawn; 1 for its own size. */
    float scale();

    /** Returns the text shown under the picture, or {@code null} if it has none. */
    @Nullable
    ArcanumText text();
}
