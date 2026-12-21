package io.pengudev.arcana.wand;

import net.minecraft.resources.ResourceLocation;

/**
 * A kind of focus, which goes on a casting device that {@linkplain DeviceType#canHoldFocus() can hold
 * one} so it can cast a spell. The player picks which of their foci to put on their device with a
 * hotkey. Register one with {@link io.pengudev.arcana.event.RegisterWandPartsEvent}.
 *
 * @param id    the focus's id, e.g. {@code arcana:wand_focus}
 * @param model the model drawn on top of a device holding the focus. Every model in
 *              {@code assets/<namespace>/models/item/wands/foci/} is loaded for this
 */
public record Focus(ResourceLocation id, ResourceLocation model) {

    /**
     * Makes a focus whose model is {@code <namespace>:item/wands/foci/<path>}, e.g.
     * {@code arcana:item/wands/foci/wand_focus}.
     */
    public Focus(ResourceLocation id) {
        this(id, new ResourceLocation(id.getNamespace(), "item/wands/foci/" + id.getPath()));
    }

    /** Returns the translation key of the focus's name, e.g. {@code arcana.focus.wand_focus}. */
    public String translationKey() {
        return id.getNamespace() + ".focus." + id.getPath();
    }
}
