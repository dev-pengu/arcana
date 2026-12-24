package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

/**
 * API module for scanning: players study items, blocks, creatures and each other with the scanner,
 * once each,
 * and learn their aspects as {@linkplain ResearchPointsAPI research points}. Scans also meet
 * {@linkplain io.pengudev.arcana.research.KnowledgeTrigger knowledge triggers}. Get it from
 * {@code ArcanaAPI.get().scanning()}.
 *
 * <p>
 * An item stack is scanned as its item plus its parts, the potion and enchantments its NBT says it
 * carries and anything {@linkplain io.pengudev.arcana.research.ScanPartProvider providers} add; see
 * {@link #getTargets}. Each is a target of its own, recorded and giving points only the first time,
 * so a second Sharpness book gives nothing, but an enchanted book of Sharpness and Mending still gives
 * the Mending points.
 *
 * <p>
 * What each player has scanned is saved with the world. Methods that read it work on both sides;
 * on a client they only know about the local player, from what the server last sent. Methods that
 * change it take a {@link ServerPlayer} and only work on the server.
 */
public interface ScanAPI {

    /** Returns whether the player has scanned the target. */
    boolean hasScanned(Player player, ScanTarget target);

    /** Returns everything the player has scanned, in the order they scanned it, as a read-only view. */
    Set<ScanTarget> getScans(Player player);

    /**
     * Returns what scanning an item stack scans: its item first, then its parts, the potion type and
     * enchantments it carries and whatever registered
     * {@linkplain io.pengudev.arcana.research.ScanPartProvider providers} add, each once.
     *
     * @param stack the stack
     * @return the targets, as a new list; empty for an empty stack
     */
    List<ScanTarget> getTargets(ItemStack stack);

    /** How many points of {@code arcana:human} scanning a player gives. */
    int PLAYER_HUMAN_POINTS = 2;
    /** How many other aspects, neither primal nor human, picked at random, scanning a player gives. */
    int PLAYER_RANDOM_ASPECTS = 2;
    /** The fewest points of each random aspect scanning a player gives. */
    int PLAYER_RANDOM_MIN = 2;
    /** The most points of each random aspect scanning a player gives. */
    int PLAYER_RANDOM_MAX = 4;
    /** How many points of each of its aspects scanning an aura node gives, however much vis it holds. */
    int NODE_ASPECT_POINTS = 3;

    /**
     * Returns the research points a first scan of the target always gives: its aspects, from the
     * {@code arcana/item_aspects}, {@code arcana/entity_aspects}, {@code arcana/block_aspects},
     * {@code arcana/potion_aspects} or {@code arcana/enchantment_aspects} datapack files (see
     * {@link AspectAPI}), as whole numbers. A block with an item form scans as its item, so only blocks
     * with no item form use the block aspect files. An item target's points are its item's alone, not
     * counting the parts of any stack: those are targets of their own.
     *
     * <p>
     * A player gives {@link #PLAYER_HUMAN_POINTS} human. Scanning one also gives
     * {@link #PLAYER_RANDOM_ASPECTS} other aspects, picked at random when scanned, of
     * {@link #PLAYER_RANDOM_MIN} to {@link #PLAYER_RANDOM_MAX} points each; those aren't included here.
     *
     * <p>
     * A node target's points depend on the node, which the target alone doesn't say, so this returns none
     * for it. Scanning a node with the scanner gives {@link #NODE_ASPECT_POINTS} of each of its aspects.
     */
    AspectList getPoints(ScanTarget target);

    /**
     * Scans a target for a player. The first time, records the scan, gives them the target's
     * {@linkplain #getPoints research points} and unlocks any automatic knowledge whose trigger it
     * meets. Posts {@link io.pengudev.arcana.event.ScanEvent.Scan}, which can stop it, then
     * {@link io.pengudev.arcana.event.ScanEvent.Scanned}.
     *
     * @return what happened, and the points given
     */
    ScanResult scan(ServerPlayer player, ScanTarget target);

    /**
     * Scans several targets together for a player, as scanning an item stack scans its
     * {@linkplain #getTargets targets}. Those the player hasn't scanned yet are recorded and give
     * their points together, and the player sees one toast for them all.
     *
     * <p>
     * If any target not yet scanned has an aspect the player can't discover yet, none is scanned:
     * the result is {@link Outcome#LACKING_KNOWLEDGE}. A {@link io.pengudev.arcana.event.ScanEvent.Scan}
     * is posted for each target not yet scanned, and a cancelled one is left out, while the others are
     * still scanned.
     *
     * @param targets what to scan, e.g. from {@link #getTargets}
     * @return {@link Outcome#SCANNED} if any target was scanned, with all the points given;
     *         {@link Outcome#ALREADY_SCANNED} if the player had scanned them all; otherwise why none
     *         was
     */
    ScanResult scan(ServerPlayer player, List<ScanTarget> targets);

    /**
     * Scans an item stack for a player: its {@linkplain #getTargets targets} together, as
     * {@link #scan(ServerPlayer, List)} does. A scannable {@link io.pengudev.arcana.aspect.AspectCarrier} gives the
     * aspects the stack carries rather than its item's aspect data.
     *
     * @return what happened, and the points given; {@link Outcome#NOT_SCANNABLE} if the stack has nothing to scan
     */
    ScanResult scan(ServerPlayer player, ItemStack stack);

    /**
     * Forgets that the player scanned the target, so they can scan it again. Doesn't take back the
     * points or any knowledge it unlocked.
     *
     * @return whether they had scanned it
     */
    boolean forget(ServerPlayer player, ScanTarget target);

    /**
     * Forgets everything the player has scanned.
     *
     * @return how many scans were forgotten
     */
    int forgetAll(ServerPlayer player);

    /**
     * The outcome of {@link #scan}.
     *
     * @param outcome what happened
     * @param points  the research points given; empty unless it was {@link Outcome#SCANNED}
     */
    record ScanResult(Outcome outcome, AspectList points) {}

    /** What happened when scanning. */
    enum Outcome {

        /** A first scan: it was recorded and its points given. */
        SCANNED,
        /** The player had already scanned it. */
        ALREADY_SCANNED,
        /** It can't be scanned by this player: players can't scan themselves. */
        NOT_SCANNABLE,
        /** A {@link io.pengudev.arcana.event.ScanEvent.Scan} listener stopped it. */
        CANCELLED,
        /**
         * It has an aspect the player can't discover yet, a combination of aspects they haven't
         * discovered, so they lack the knowledge to make sense of it. Nothing is recorded, so they
         * can scan it again once they know more.
         */
        LACKING_KNOWLEDGE
    }
}
