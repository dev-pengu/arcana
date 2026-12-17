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
     * Returns whether the player has met the knowledge's {@linkplain Knowledge#trigger() trigger}.
     * Knowledge with no trigger is always met.
     */
    boolean isTriggerMet(Player player, Knowledge knowledge);

    /**
     * Returns whether the player could unlock the knowledge now: it is loaded, they don't have it
     * yet, they have all of its prerequisites and they have met its trigger.
     */
    boolean canUnlock(Player player, Knowledge knowledge);

    // -----------------------------------------------------------------
    // Player knowledge: server only
    // -----------------------------------------------------------------

    /**
     * Unlocks knowledge for a player, if they have all of its prerequisites and have met its
     * {@linkplain Knowledge#trigger() trigger}. Doesn't take its
     * {@linkplain Knowledge#aspects() aspects}: charge those first.
     *
     * <p>
     * Posts {@link io.pengudev.arcana.event.KnowledgeEvent.Unlock}, which can stop it, and then
     * {@link io.pengudev.arcana.event.KnowledgeEvent.Unlocked}.
     *
     * @return what happened
     */
    // TODO: once research notes and the research mini-game exist, charge Knowledge#aspects() for
    // RESEARCH knowledge when it is researched, as purchase() does for PURCHASE knowledge.
    UnlockResult unlock(ServerPlayer player, Knowledge knowledge);

    /**
     * Buys {@linkplain Knowledge.UnlockMethod#PURCHASE purchase} knowledge for a player: if they have
     * its prerequisites and enough {@linkplain ResearchPointsAPI research points}, takes its
     * {@linkplain Knowledge#aspects() aspects} from their points and unlocks it. This is what
     * clicking it in the arcanum does.
     *
     * <p>
     * Posts the same events as {@link #unlock}; if a listener stops it, no points are taken.
     *
     * @return what happened: {@link UnlockResult#NOT_PURCHASABLE} for knowledge unlocked another way,
     *         {@link UnlockResult#CANNOT_AFFORD} if the player is short of points, or any result of
     *         {@link #unlock}
     */
    UnlockResult purchase(ServerPlayer player, Knowledge knowledge);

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
     * Unlocks every {@linkplain Knowledge.UnlockMethod#AUTOMATIC automatic} knowledge the player can
     * now unlock: they have its prerequisites and have met its {@linkplain Knowledge#trigger()
     * trigger}, if it has one. Unlocking one can make another unlockable, so this repeats until
     * nothing changes.
     *
     * <p>
     * Arcana calls this after every unlock and scan, when a player logs in and after
     * {@code /reload}, so automatic knowledge is unlocked as soon as it can be. A mod with its own
     * trigger type calls it when one of its triggers might have become met.
     *
     * @return the knowledge that was unlocked, in order
     */
    List<Knowledge> unlockAutomatic(ServerPlayer player);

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
        /** The player hasn't met the knowledge's {@linkplain Knowledge#trigger() trigger}. */
        TRIGGER_NOT_MET,
        /** The knowledge isn't loaded, e.g. it was removed by {@code /reload}. */
        NOT_LOADED,
        /** A {@link io.pengudev.arcana.event.KnowledgeEvent.Unlock} listener stopped it. */
        CANCELLED,
        /** {@link #purchase} only: the knowledge isn't bought with research points. */
        NOT_PURCHASABLE,
        /** {@link #purchase} only: the player doesn't have enough research points. */
        CANNOT_AFFORD;

        /** Returns whether the player has the knowledge afterwards. */
        public boolean hasKnowledge() {
            return this == UNLOCKED || this == ALREADY_UNLOCKED;
        }
    }
}
