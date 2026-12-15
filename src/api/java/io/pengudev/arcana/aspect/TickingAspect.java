package io.pengudev.arcana.aspect;

/** An aspect with an ongoing effect that runs every tick while it is held, such as taint. */
public interface TickingAspect extends Aspect {

    /**
     * Runs this aspect's effect for one tick.
     *
     * @param sender whatever is holding the aspect and ticking it, such as a container
     */
    void aspectTick(Object sender);
}
