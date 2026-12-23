package io.pengudev.arcana.node;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What a {@link NodeType} does each tick beyond the regenerating every node does. Give one to the
 * type's constructor; types without one do nothing extra.
 */
@FunctionalInterface
public interface NodeBehaviour {

    /** Does nothing. */
    NodeBehaviour NONE = (level, pos, node) -> {};

    /**
     * Called every server tick of a node of the type, after it regenerates. The node may be removed
     * during the tick, for example by draining it.
     *
     * @param level the level the node is in
     * @param pos   the node's position
     * @param node  the node
     */
    void tick(ServerLevel level, BlockPos pos, AuraNode node);
}
