package io.pengudev.arcana.research.arcanum;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * A page showing how to assemble a multiblock: the item to click it with, above the structure drawn
 * on an isometric grid, with an optional title and text. Its type is {@code arcana:multiblock}.
 */
public interface MultiblockEntryPage extends EntryPage {

    /** Returns the title shown above the structure, or {@code null} to use what it makes. */
    @Nullable
    ArcanumText title();

    /**
     * Returns the multiblock's id, e.g. {@code arcana:research_table}. It isn't checked when the page
     * loads, so it may not exist.
     */
    ResourceLocation multiblock();

    /** Returns the text shown under the structure, or {@code null} if it has none. */
    @Nullable
    ArcanumText text();
}
