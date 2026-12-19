package io.pengudev.arcana.research;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Something a player has to do in the world before they can unlock a piece of
 * {@link Knowledge}, such as scanning a particular item. Read from the {@code "trigger"} object of a
 * knowledge file, whose {@code "type"} picks the trigger type:
 *
 * <pre>{@code
 * "trigger": {"type": "arcana:scan", "item": "minecraft:amethyst_shard"}
 * }</pre>
 *
 * <p>
 * A trigger only gates the knowledge: once it is met, research and purchase knowledge can be
 * researched or bought as usual, while {@linkplain Knowledge.UnlockMethod#AUTOMATIC automatic}
 * knowledge is unlocked straight away, as soon as its prerequisites are too.
 *
 * <p>
 * Whether a trigger is met is worked out from the player's state each time it is asked, so a
 * trigger added by {@code /reload} counts what the player has already done. A mod whose own trigger
 * type can become met should call {@link io.pengudev.arcana.module.KnowledgeAPI#unlockAutomatic} when
 * it might have, so automatic knowledge is unlocked. Trigger types are registered with
 * {@link io.pengudev.arcana.event.RegisterKnowledgeTriggerTypesEvent}.
 */
public interface KnowledgeTrigger {

    /** Returns this trigger's type: the {@code "type"} in its JSON. */
    ResourceLocation type();

    /**
     * Returns whether the player has met this trigger. Must work on both sides: on a client it is
     * only asked about the local player.
     */
    boolean isMet(Player player);

    /**
     * Describes what the player has to do, e.g. "Scan Amethyst Shard", for the arcanum's tooltip on
     * the knowledge's entry. Called on the client. Null shows a general hint instead.
     */
    default @Nullable Component description() {
        return null;
    }

    /**
     * Returns the triggers the arcanum lists for this one, each on its own line with a tick once it
     * is met: just this trigger, unless it is made of several that must all be met, such as
     * {@code arcana:all_of}.
     */
    default List<KnowledgeTrigger> parts() {
        return List.of(this);
    }

    /**
     * Writes this trigger in the format of a knowledge file's {@code "trigger"} object, including its
     * {@code "type"}, so that reading it back gives an equal trigger.
     */
    JsonObject serialize();

    /** Reads one type of trigger from JSON. */
    @FunctionalInterface
    interface Reader {

        /**
         * Reads a trigger of this type.
         *
         * @param type this trigger type's id
         * @param json the trigger's JSON, including its {@code "type"}
         * @throws com.google.gson.JsonParseException if the JSON is invalid
         */
        KnowledgeTrigger read(ResourceLocation type, JsonObject json);
    }
}
