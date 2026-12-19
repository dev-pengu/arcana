package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.CombinationAspect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;

/**
 * API module for players' research points: a pool of whole points per aspect that players earn
 * and spend on research. Get it from {@code ArcanaAPI.get().researchPoints()}.
 *
 * <p>
 * A player can hold points in any aspect, primal or compound, with no limit. Points are saved with
 * the world, so they survive death and are kept for players who are offline.
 *
 * <p>
 * Methods that read points work on both sides. On a client they only know about the local player,
 * from what the server last sent; any other player has none. Methods that change points take a
 * {@link ServerPlayer} and only work on the server, which saves the change and sends it to the
 * player.
 *
 * <p>
 * Amounts of several aspects, such as a cost, are {@link AspectList}s, like
 * {@link io.pengudev.arcana.research.Knowledge#aspects()}. Points are whole, so every amount in
 * one must be a whole number: methods taking one throw {@link IllegalArgumentException} if it
 * has a fraction.
 *
 * <p>
 * Players can turn points into points of a {@linkplain CombinationAspect combination aspect} by
 * {@linkplain #combine combining} its two parts, which discovers it if it is new to them. New
 * players are given
 * {@link #STARTING_PRIMAL_POINTS} of each primal aspect the first time they open the arcanum.
 */
public interface ResearchPointsAPI {

    /** How many points of each primal aspect a player is given when they first open the arcanum. */
    int STARTING_PRIMAL_POINTS = 20;

    // -----------------------------------------------------------------
    // Either side
    // -----------------------------------------------------------------

    /** Returns how many points of the aspect the player has. */
    int getPoints(Player player, Aspect aspect);

    /**
     * Returns every aspect the player has points in, in the order aspects were registered.
     *
     * @return a new map, without aspects at zero, that the caller may keep
     */
    Map<Aspect, Integer> getAllPoints(Player player);

    /** Returns whether the player has enough points to pay the cost. */
    boolean canAfford(Player player, AspectList cost);

    /**
     * Returns whether the player has discovered the aspect. Everyone knows the primal aspects; any
     * other is discovered the first time the player gains points in it, as scanning and combining
     * give them, as long as they have discovered both its parts. Points in an aspect they can't
     * discover yet are kept, and discover it once they discover its parts. Until it is discovered,
     * it is shown as unknown.
     */
    boolean isDiscovered(Player player, Aspect aspect);

    /**
     * Returns whether the player knows the aspect or could discover it now: it is discovered, a
     * primal, or a combination of two discovered aspects. Scanning something with an aspect the
     * player can't discover fails.
     */
    boolean canDiscover(ServerPlayer player, Aspect aspect);

    /** Returns the aspects the player has discovered, primals included, in the order they were registered. */
    List<Aspect> getDiscovered(Player player);

    // -----------------------------------------------------------------
    // Server only
    // -----------------------------------------------------------------

    /**
     * Gives the player points of an aspect.
     *
     * @param amount how many points to give; zero or less does nothing
     * @return how many points of the aspect the player has afterwards
     */
    int addPoints(ServerPlayer player, Aspect aspect, int amount);

    /** Gives the player points of every aspect in the list. */
    void addPoints(ServerPlayer player, AspectList points);

    /**
     * Takes points of an aspect away from the player, down to zero at most.
     *
     * @param amount how many points to take; zero or less does nothing
     * @return how many points were taken, which is less than {@code amount} if the player didn't have
     *         that many
     */
    int removePoints(ServerPlayer player, Aspect aspect, int amount);

    /**
     * Sets how many points of an aspect the player has.
     *
     * @param amount the new count; less than zero counts as zero
     */
    void setPoints(ServerPlayer player, Aspect aspect, int amount);

    /**
     * Takes the cost from the player's points, if they can afford all of it. Either all of it is
     * taken or none.
     *
     * @return whether the cost was taken
     */
    boolean spend(ServerPlayer player, AspectList cost);

    /**
     * Combines two aspects into the combination aspect made from them: takes {@code count} points of
     * each part and gives {@code count} points of the combination. Either all of it happens or none.
     * The parts can be given in either order.
     *
     * @param count how many points of the combination to make; at least 1
     * @return what happened
     */
    CombineResult combine(ServerPlayer player, Aspect first, Aspect second, int count);

    /**
     * Gives the player {@link #STARTING_PRIMAL_POINTS} of each primal aspect, unless they have been
     * given them before. Arcana calls this when a player opens the arcanum. Resetting a player's
     * points doesn't let them have the starting points again.
     *
     * @return whether the points were given now
     */
    boolean giveStartingPoints(ServerPlayer player);

    /**
     * Takes all of the player's points away, including points of aspects that aren't registered now.
     *
     * @return how many aspects the player had points in
     */
    int resetPoints(ServerPlayer player);

    /**
     * Discovers the aspect for the player without giving them points, showing them a toast for it.
     * Only if they have discovered both its parts: see {@link #canDiscover}.
     *
     * @return whether it was new to them and discovered
     */
    boolean discover(ServerPlayer player, Aspect aspect);

    /**
     * Forgets that the player discovered the aspect. Points they hold in it are kept, and gaining
     * more discovers it again. Primals can't be forgotten.
     *
     * @return whether they had discovered it
     */
    boolean forgetDiscovery(ServerPlayer player, Aspect aspect);

    /**
     * Forgets every aspect the player discovered, leaving them only the primals.
     *
     * @return how many aspects were forgotten
     */
    int forgetAllDiscoveries(ServerPlayer player);

    /** The outcome of {@link #combine}. */
    enum CombineResult {

        /** The aspects were combined. */
        COMBINED,
        /** No combination aspect is made from the two aspects. */
        NO_COMBINATION,
        /** The player doesn't have enough points of the parts. */
        CANNOT_AFFORD,
        /** The count was less than 1. */
        INVALID_COUNT
    }
}
