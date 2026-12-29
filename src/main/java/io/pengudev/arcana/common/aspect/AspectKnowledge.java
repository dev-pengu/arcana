package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Whether an aspect is known where the calling code runs, for naming items after it. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectKnowledge {

    /**
     * On the client, whether the player has discovered the aspect; on the server, always true, as names there are
     * not shown to a player.
     */
    public static boolean isKnownHere(Aspect aspect) {
        return !EffectiveSide.get().isClient() ||
                !Boolean.FALSE
                        .equals(DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AspectDisplay.isKnown(aspect)));
    }
}
