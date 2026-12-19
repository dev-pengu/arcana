package io.pengudev.arcana.event;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

import lombok.Getter;

/**
 * Posted on the Forge event bus, on the server, after a player discovers an aspect: by scanning
 * something with it, combining it at the research table, or otherwise gaining research points in
 * it. See {@link io.pengudev.arcana.module.ResearchPointsAPI#isDiscovered}.
 */
public class AspectDiscoveredEvent extends PlayerEvent {

    /** The aspect discovered. */
    @Getter
    private final Aspect aspect;

    public AspectDiscoveredEvent(ServerPlayer player, Aspect aspect) {
        super(player);
        this.aspect = aspect;
    }

    @Override
    public ServerPlayer getEntity() {
        return (ServerPlayer) super.getEntity();
    }
}
