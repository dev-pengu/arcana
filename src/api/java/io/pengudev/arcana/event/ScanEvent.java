package io.pengudev.arcana.event;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

import lombok.Getter;

/**
 * Posted on the Forge event bus, on the server, when a player scans something for the first time.
 * See {@link io.pengudev.arcana.module.ScanAPI}.
 */
public abstract class ScanEvent extends PlayerEvent {

    /** What is being scanned. */
    @Getter
    private final ScanTarget target;

    protected ScanEvent(ServerPlayer player, ScanTarget target) {
        super(player);
        this.target = target;
    }

    @Override
    public ServerPlayer getEntity() {
        return (ServerPlayer) super.getEntity();
    }

    /** Posted before a first scan is recorded. Cancel it to stop the scan: nothing is recorded or given. */
    @Cancelable
    public static class Scan extends ScanEvent {

        public Scan(ServerPlayer player, ScanTarget target) {
            super(player, target);
        }
    }

    /** Posted after a first scan has been recorded and its research points given. */
    public static class Scanned extends ScanEvent {

        /** The research points the player was given. */
        @Getter
        private final AspectList points;

        public Scanned(ServerPlayer player, ScanTarget target, AspectList points) {
            super(player, target);
            this.points = points;
        }
    }
}
