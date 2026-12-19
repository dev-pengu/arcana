package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Persistable;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * The player progress one trigger type reads, and how to keep it: a strategy for
 * {@link io.pengudev.arcana.server.research.TriggerManager}, which does the saving, syncing,
 * unlocking and toasts the same way for every type. Registered with the trigger type it serves in
 * {@link KnowledgeTriggers}.
 *
 * <p>
 * The server sends the client all of a type's progress as one payload, written by {@link #write} and
 * read back by {@link #read}, so the trigger can check it on the client too. When progress changes,
 * call {@code TriggerManager.change} so automatic knowledge is unlocked and the player told.
 *
 * @param <S> the progress Arcana saves for each player; {@link Persistable} if it saves none
 */
public interface TriggerProgress<S extends Persistable> {

    /** The trigger type this progress serves; also its key in saves and packets. */
    ResourceLocation type();

    /** A player's empty saved progress, or null if Arcana saves none, e.g. vanilla keeps it. */
    default @Nullable S newState() {
        return null;
    }

    /** On the server: writes all the player's progress for their client. */
    void write(ServerPlayer player, FriendlyByteBuf buf);

    /** On the client: replaces the local player's progress with what {@link #write} sent. */
    void read(FriendlyByteBuf buf);

    /** The player's progress, one entry per thing done, for {@code /arcana triggers list}. */
    Collection<String> list(ServerPlayer player);

    /**
     * Forgets the player's progress, for {@code /arcana triggers reset}; the caller saves and syncs.
     *
     * @return how many things were forgotten; 0 if this progress can't be reset here
     */
    default int reset(ServerPlayer player) {
        return 0;
    }

    /** Adds this type's own subcommands under {@code /arcana triggers}. */
    default void addCommands(LiteralArgumentBuilder<CommandSourceStack> triggers, CommandBuildContext context) {}
}
