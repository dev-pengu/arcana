package io.pengudev.arcana.event;

import io.pengudev.arcana.research.Knowledge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

import lombok.Getter;

/**
 * Posted on the Forge event bus, on the server, when a player's knowledge changes. See
 * {@link io.pengudev.arcana.module.KnowledgeAPI}.
 */
public abstract class KnowledgeEvent extends PlayerEvent {

    /** The knowledge that is changing. */
    @Getter
    private final Knowledge knowledge;

    protected KnowledgeEvent(ServerPlayer player, Knowledge knowledge) {
        super(player);
        this.knowledge = knowledge;
    }

    @Override
    public ServerPlayer getEntity() {
        return (ServerPlayer) super.getEntity();
    }

    /**
     * Posted before a player unlocks knowledge through
     * {@link io.pengudev.arcana.module.KnowledgeAPI#unlock}, once its prerequisites have been
     * checked. Cancel it to stop the unlock. Not posted for forced unlocks.
     */
    @Cancelable
    public static class Unlock extends KnowledgeEvent {

        public Unlock(ServerPlayer player, Knowledge knowledge) {
            super(player, knowledge);
        }
    }

    /** Posted after a player has unlocked knowledge, however it happened. */
    public static class Unlocked extends KnowledgeEvent {

        public Unlocked(ServerPlayer player, Knowledge knowledge) {
            super(player, knowledge);
        }
    }

    /** Posted after knowledge has been taken away from a player. */
    public static class Revoked extends KnowledgeEvent {

        public Revoked(ServerPlayer player, Knowledge knowledge) {
            super(player, knowledge);
        }
    }
}
