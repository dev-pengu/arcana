package io.pengudev.arcana.module;

import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * API module for looking up knowledge and for checking and changing which knowledge players have
 * unlocked. Get it from {@code ArcanaAPI.get().knowledge()}.
 *
 * <p>
 * Knowledge comes from the {@code arcana/knowledge} folder of datapacks; see {@link Knowledge}. The
 * server sends it to clients, so lookups work on both sides, each giving that side's copy.
 *
 * <p>
 * Methods that read a player's knowledge work on both sides. On a client they only know about the
 * local player, from what the server last sent; for any other player they report nothing unlocked.
 * Methods that change it take a {@link ServerPlayer} and only work on the server, which saves the
 * change with the world and sends it to the player.
 */
public interface KnowledgeAPI {

    // -----------------------------------------------------------------
    // Loaded knowledge
    // -----------------------------------------------------------------

    /**
     * Looks up loaded knowledge by its id.
     *
     * @return the knowledge, or {@code null} if none is loaded with that id
     */
    @Nullable
    Knowledge get(ResourceLocation id);

    /** Returns all loaded knowledge, ordered by id. */
    Collection<Knowledge> getAll();

    // -----------------------------------------------------------------
    // Player knowledge: either side
    // -----------------------------------------------------------------

    /** Returns whether the player has unlocked the knowledge. */
    boolean hasUnlocked(Player player, Knowledge knowledge);

    /** Returns all the loaded knowledge the player has unlocked. */
    Set<Knowledge> getUnlocked(Player player);

    /**
     * Returns the direct prerequisites of the knowledge that the player has not unlocked yet.
     *
     * @return the missing prerequisites, in the order the knowledge lists them; empty if there are none
     */
    List<Knowledge> getMissingPrerequisites(Player player, Knowledge knowledge);

    /**
     * Returns whether the player could unlock the knowledge now: it is loaded, they don't have it
     * yet, and they have all of its prerequisites.
     */
    boolean canUnlock(Player player, Knowledge knowledge);

    // -----------------------------------------------------------------
    // Player knowledge: server only
    // -----------------------------------------------------------------

    /**
     * Unlocks knowledge for a player, if they have all of its prerequisites. Doesn't take its
     * {@linkplain Knowledge#aspects() aspects}: charge those first.
     *
     * <p>
     * Posts {@link io.pengudev.arcana.event.KnowledgeEvent.Unlock}, which can stop it, and then
     * {@link io.pengudev.arcana.event.KnowledgeEvent.Unlocked}.
     *
     * @return what happened
     */
    // TODO: follow up once there is a player aspect pool: charge Knowledge#aspects() from it when
    // researching (here or in the research table flow) and add a result for "can't afford it".
    UnlockResult unlock(ServerPlayer player, Knowledge knowledge);

    /**
     * Unlocks knowledge for a player along with every prerequisite they are missing, at any depth,
     * prerequisites first. Meant for commands and rewards. Posts
     * {@link io.pengudev.arcana.event.KnowledgeEvent.Unlocked} for each, but not the cancellable
     * {@link io.pengudev.arcana.event.KnowledgeEvent.Unlock}.
     *
     * @return the knowledge that was newly unlocked, in the order it was unlocked; empty if the player
     *         already had it all or it isn't loaded
     */
    List<Knowledge> forceUnlock(ServerPlayer player, Knowledge knowledge);

    /**
     * Takes knowledge away from a player, along with all unlocked knowledge that depends on it at any
     * depth, so that a player never has knowledge without its prerequisites. Posts
     * {@link io.pengudev.arcana.event.KnowledgeEvent.Revoked} for each.
     *
     * @return the knowledge that was taken away; empty if the player didn't have it
     */
    List<Knowledge> revoke(ServerPlayer player, Knowledge knowledge);

    /**
     * Takes all knowledge away from a player, including ids that aren't loaded now, such as ones from
     * a removed datapack. Doesn't post events.
     *
     * @return how many entries were removed
     */
    int revokeAll(ServerPlayer player);

    /** The outcome of {@link #unlock}. */
    enum UnlockResult {

        /** The knowledge was unlocked. */
        UNLOCKED,
        /** The player already had it. */
        ALREADY_UNLOCKED,
        /** The player is missing at least one prerequisite. */
        MISSING_PREREQUISITES,
        /** The knowledge isn't loaded, e.g. it was removed by {@code /reload}. */
        NOT_LOADED,
        /** A {@link io.pengudev.arcana.event.KnowledgeEvent.Unlock} listener stopped it. */
        CANCELLED;

        /** Returns whether the player has the knowledge afterwards. */
        public boolean hasKnowledge() {
            return this == UNLOCKED || this == ALREADY_UNLOCKED;
        }
    }
}
