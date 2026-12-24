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

    private static final float EPSILON = 1.0E-4F;

    /** Draws as {@link #draw(AuraNode, VisHandler, float, float, float)} does, leaving nothing and harming normally. */
    public static float draw(AuraNode node, VisHandler vis, float amount) {
        return draw(node, vis, amount, 0, 1);
    }

    /**
     * Draws up to the amount of the {@linkplain #next next aspect}, as much as the holder has room for.
     *
     * @param reserve          how much of the aspect to leave in the node
     * @param damageMultiplier scales the chance that draining the aspect to nothing harms the node
     * @return how much was drawn
     */
    public static float draw(AuraNode node, VisHandler vis, float amount, float reserve, float damageMultiplier) {
        Aspect aspect = next(node, vis, reserve);
        if (aspect == null) {
            return 0;
        }
        float available = node.getVis(aspect) - reserve;
        float room = vis.insert(aspect, Math.min(amount, available), true);
        float taken = node.drain(aspect, room, false, damageMultiplier);
        if (taken > 0) {
            vis.insert(aspect, taken, false);
        }
        return taken;
    }

    /** Returns the aspect drawing takes next, leaving nothing behind. */
    public static @Nullable Aspect next(AuraNode node, VisHandler vis) {
        return next(node, vis, 0);
    }

    /**
     * Returns the aspect drawing takes next: the first the node holds more than the reserve of and the holder
     * has room for, or {@code null} if there is none.
     */
    public static @Nullable Aspect next(AuraNode node, VisHandler vis, float reserve) {
        for (Aspect aspect : node.getAspects()) {
            float available = node.getVis(aspect) - reserve;
            if (available > EPSILON && vis.insert(aspect, available, true) > 0) {
                return aspect;
            }
        }
        return null;
    }

    /** Returns whether the node holds any vis the holder has room for. */
    public static boolean canDraw(AuraNode node, VisHandler vis) {
        return canDraw(node, vis, 0);
    }

    /** Returns whether the node holds any vis beyond the reserve that the holder has room for. */
    public static boolean canDraw(AuraNode node, VisHandler vis, float reserve) {
        return next(node, vis, reserve) != null;
    }
}
