package io.pengudev.arcana.common.node;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.vis.VisHandler;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * Drawing vis from an aura node into something that holds vis, as a casting device does while its holder
 * holds right click on a node.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeDrawing {

    /**
     * Draws up to the amount of the {@linkplain #next next aspect}, as much as the holder has room for.
     *
     * @return how much was drawn
     */
    public static float draw(AuraNode node, VisHandler vis, float amount) {
        Aspect aspect = next(node, vis);
        if (aspect == null) {
            return 0;
        }
        float room = vis.insert(aspect, Math.min(amount, node.getVis(aspect)), true);
        float taken = node.drain(aspect, room, false);
        if (taken > 0) {
            vis.insert(aspect, taken, false);
        }
        return taken;
    }

    /**
     * Returns the aspect drawing takes next: the first the node holds some of and the holder has room for, or
     * {@code null} if there is none.
     */
    public static @Nullable Aspect next(AuraNode node, VisHandler vis) {
        for (Aspect aspect : node.getAspects()) {
            float held = node.getVis(aspect);
            if (held > 0 && vis.insert(aspect, held, true) > 0) {
                return aspect;
            }
        }
        return null;
    }

    /** Returns whether the node holds any vis the holder has room for. */
    public static boolean canDraw(AuraNode node, VisHandler vis) {
        return next(node, vis) != null;
    }
}
