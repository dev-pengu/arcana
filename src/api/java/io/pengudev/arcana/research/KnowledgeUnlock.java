package io.pengudev.arcana.research;

import net.minecraft.resources.ResourceLocation;

/**
 * Something a piece of {@link Knowledge} unlocks for the players who have it, such as a device effect. Read from
 * the {@code "unlocks"} list of a knowledge file; each entry names the kind of thing unlocked and its id:
 *
 * <pre>{@code
 * "unlocks": [
 *   {"type": "arcana:device_effect", "id": "arcana:double_draw"}
 * ]
 * }</pre>
 *
 * <p>
 * Knowledge only lists its unlocks. Whatever the unlocked things belong to asks for them, through
 * {@link Knowledge#unlocks(ResourceLocation)}. Unlock types are registered with
 * {@link io.pengudev.arcana.event.RegisterKnowledgeUnlockTypesEvent}, so knowledge that names an unknown type or
 * id is reported when it loads. It still loads, and the unknown unlock does nothing.
 *
 * @param type the kind of thing unlocked, e.g. {@link #DEVICE_EFFECT}
 * @param id   the id of the thing unlocked, e.g. {@code arcana:double_draw}
 */
public record KnowledgeUnlock(ResourceLocation type, ResourceLocation id) {

    /**
     * Unlocks a {@linkplain io.pengudev.arcana.wand.DeviceEffect device effect} on every casting device the player
     * uses. The id is a {@linkplain io.pengudev.arcana.event.RegisterWandPartsEvent#register(
     * io.pengudev.arcana.wand.DeviceEffect) registered} effect's.
     */
    public static final ResourceLocation DEVICE_EFFECT = new ResourceLocation("arcana", "device_effect");

    /** A kind of unlock, registered with {@link io.pengudev.arcana.event.RegisterKnowledgeUnlockTypesEvent}. */
    @FunctionalInterface
    public interface Type {

        /**
         * Returns whether the id names something this type can unlock, e.g. a registered device effect. Asked when
         * knowledge loads, after every mod has registered its content.
         */
        boolean exists(ResourceLocation id);
    }
}
