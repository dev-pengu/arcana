package io.pengudev.arcana.wand;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A kind of cap for casting devices, e.g. iron or gold. With a {@linkplain Core core} it decides a
 * device's {@linkplain DeviceStats stats}: the cap adds vis capacity and decides how complex a spell
 * the device can cast. Every cap on a device is the same kind. Register one with
 * {@link io.pengudev.arcana.event.RegisterWandPartsEvent}.
 *
 * @param id         the cap's id, e.g. {@code arcana:gold}
 * @param tier       how advanced the cap is, from 0; it only goes on a core of the same tier or higher
 * @param visStorage how much vis of each primal aspect the cap adds to a device
 * @param complexity how complex a spell the cap lets a device cast
 * @param texture    the cap's texture on a device model, which must be on the block atlas
 * @param effects    the {@linkplain DeviceEffect bonus effects} the cap gives a device
 */
public record Cap(ResourceLocation id, int tier, int visStorage, int complexity, ResourceLocation texture,
                  List<DeviceEffect> effects) {

    /**
     * Makes a cap whose texture is {@code <namespace>:models/wands/caps/<path>_cap}, e.g.
     * {@code arcana:models/wands/caps/gold_cap}.
     */
    public Cap(ResourceLocation id, int tier, int visStorage, int complexity) {
        this(id, tier, visStorage, complexity,
                new ResourceLocation(id.getNamespace(), "models/wands/caps/" + id.getPath() + "_cap"));
    }

    /** Makes a cap with no bonus effects. */
    public Cap(ResourceLocation id, int tier, int visStorage, int complexity, ResourceLocation texture) {
        this(id, tier, visStorage, complexity, texture, List.of());
    }

    public Cap {
        if (tier < 0 || visStorage < 0 || complexity < 0) {
            throw new IllegalArgumentException("Cap " + id + " can't have negative stats");
        }
        effects = List.copyOf(effects);
    }

    /** Returns a copy of this cap with the bonus effects in place of its own. */
    public Cap withEffects(DeviceEffect... effects) {
        return new Cap(id, tier, visStorage, complexity, texture, List.of(effects));
    }

    /** Returns the translation key of the cap's prefix in a device's name, e.g. {@code arcana.cap.gold}. */
    public String translationKey() {
        return id.getNamespace() + ".cap." + id.getPath();
    }
}
