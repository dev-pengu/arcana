package io.pengudev.arcana.wand;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A kind of core for casting devices, e.g. greatwood or silverwood. With a {@linkplain Cap cap} it
 * decides a device's {@linkplain DeviceStats stats}: the core adds vis capacity and decides how
 * difficult a spell the device can cast. The same kind of core makes a wand core, and from those staff
 * and gauntlet cores. Register one with {@link io.pengudev.arcana.event.RegisterWandPartsEvent}.
 *
 * @param id         the core's id, e.g. {@code arcana:silverwood}
 * @param tier       how advanced the core is, from 0; it takes caps of the same tier or lower
 * @param visStorage how much vis of each primal aspect the core adds to a device
 * @param difficulty how difficult a spell the core lets a device cast
 * @param texture    the core's texture on a device model, which must be on the block atlas
 * @param hud        the frame of the vis meter shown while a device with this core is held: a 49 by 49
 *                   texture, with 3 by 16 tubes for air, chaos and earth at (2, 24), (8, 24) and
 *                   (14, 24), filled from the top, and 16 by 3 tubes for fire, order and water at (24, 2),
 *                   (24, 8) and (24, 14), filled from the left
 * @param effects    the {@linkplain DeviceEffect bonus effects} the core gives a device
 */
public record Core(ResourceLocation id, int tier, int visStorage, int difficulty, ResourceLocation texture,
                   ResourceLocation hud, List<DeviceEffect> effects) {

    /**
     * Makes a core whose texture is {@code <namespace>:models/wands/materials/<path>_wand}, e.g.
     * {@code arcana:models/wands/materials/silverwood_wand}, and whose vis meter is
     * {@code <namespace>:textures/gui/hud/wand/core/<path>_wand.png}.
     */
    public Core(ResourceLocation id, int tier, int visStorage, int difficulty) {
        this(id, tier, visStorage, difficulty,
                new ResourceLocation(id.getNamespace(), "models/wands/materials/" + id.getPath() + "_wand"),
                new ResourceLocation(id.getNamespace(), "textures/gui/hud/wand/core/" + id.getPath() + "_wand.png"));
    }

    /** Makes a core with no bonus effects. */
    public Core(ResourceLocation id, int tier, int visStorage, int difficulty, ResourceLocation texture,
                ResourceLocation hud) {
        this(id, tier, visStorage, difficulty, texture, hud, List.of());
    }

    public Core {
        if (tier < 0 || visStorage < 0 || difficulty < 0) {
            throw new IllegalArgumentException("Core " + id + " can't have negative stats");
        }
        effects = List.copyOf(effects);
    }

    /** Returns a copy of this core with the bonus effects in place of its own. */
    public Core withEffects(DeviceEffect... effects) {
        return new Core(id, tier, visStorage, difficulty, texture, hud, List.of(effects));
    }

    /** Returns whether the cap can go on this core: it can if the cap's tier is no higher than the core's. */
    public boolean accepts(Cap cap) {
        return cap.tier() <= tier;
    }

    /** Returns the translation key of the core's name in a device's name, e.g. {@code arcana.core.silverwood}. */
    public String translationKey() {
        return id.getNamespace() + ".core." + id.getPath();
    }
}
