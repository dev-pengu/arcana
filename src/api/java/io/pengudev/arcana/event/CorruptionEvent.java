package io.pengudev.arcana.event;

import io.pengudev.arcana.corruption.CorruptionType;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

import lombok.Getter;

/**
 * Posted on the Forge event bus, on the server, about a player's corruption. See
 * {@link io.pengudev.arcana.module.CorruptionAPI}.
 */
public abstract class CorruptionEvent extends PlayerEvent {

    protected CorruptionEvent(ServerPlayer player) {
        super(player);
    }

    @Override
    public ServerPlayer getEntity() {
        return (ServerPlayer) super.getEntity();
    }

    /** Posted after a kind of corruption changed, for any reason, wearing off included. */
    @Getter
    public static class Changed extends CorruptionEvent {

        private final CorruptionType type;
        private final int before;
        private final int after;

        public Changed(ServerPlayer player, CorruptionType type, int before, int after) {
            super(player);
            this.type = type;
            this.before = before;
            this.after = after;
        }
    }
}
