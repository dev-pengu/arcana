package io.pengudev.arcana.module;

import io.pengudev.arcana.corruption.CorruptionType;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * API module for corruption: what a player carries from dabbling in the forbidden, kept as three
 * {@linkplain CorruptionType kinds}. Unlocking {@linkplain io.pengudev.arcana.research.Knowledge#forbidden()
 * forbidden knowledge} adds what it lists. Get it from {@code ArcanaAPI.get().corruption()}.
 *
 * <p>
 * Corruption is saved with the world. Methods that read it work on both sides; on a client they
 * only know about the local player, from what the server last sent. Methods that change it take a
 * {@link ServerPlayer} and only work on the server. Each change posts a
 * {@link io.pengudev.arcana.event.CorruptionEvent.Changed}.
 */
public interface CorruptionAPI {

    /** How many ticks it takes one point of {@linkplain CorruptionType#TEMPORARY temporary} corruption to wear off. */
    int TEMPORARY_DECAY_TICKS = 1200;

    /** Returns how much of a kind of corruption the player has. */
    int get(Player player, CorruptionType type);

    /** Returns the player's corruption of all kinds together. */
    int total(Player player);

    /**
     * Adds corruption.
     *
     * @param amount how much, 0 or more
     * @return the new amount of that kind
     */
    int add(ServerPlayer player, CorruptionType type, int amount);

    /**
     * Removes corruption, as far as the player has it.
     *
     * @param amount how much, 0 or more
     * @return how much was removed
     * @throws IllegalArgumentException if the kind isn't {@linkplain CorruptionType#removable() removable}
     */
    int remove(ServerPlayer player, CorruptionType type, int amount);

    /** Sets how much of a kind of corruption the player has, any kind, permanent included. For commands and the like. */
    void set(ServerPlayer player, CorruptionType type, int amount);
}
