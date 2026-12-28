package io.pengudev.arcana.common.research;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A block or item that a player must have learned knowledge to use. Players without all of it can't interact with
 * the block or use the item; {@link KnowledgeLocks} stops them and tells them so. Placing a locked block, breaking it
 * and automation aren't stopped.
 */
public interface KnowledgeLocked {

    /** The ids of the knowledge a player needs, all of it, to use this. */
    List<ResourceLocation> requiredKnowledge();
}
