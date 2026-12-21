package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;

import net.minecraft.data.PackOutput;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's aspect values for vanilla potion types, the part a potion, splash or lingering potion or
 * tipped arrow carries. A stack's aspects are its item's plus its potion's.
 *
 * <p>
 * TODO: these are starter values to try out scanning.
 */
public class ArcanaPotionAspectProvider extends RegistryAspectProvider<Potion> {

    public ArcanaPotionAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID, POTIONS);
    }

    @Override
    protected void addAspects() {
        FileBuilder<Potion> file = file("vanilla")
                .entry(Potions.WATER, aspect(WATER, 1))
                .entry(Potions.AWKWARD, aspect(WATER, 1), aspect(MANA, 1));
        family(file, new Potion[] { Potions.HEALING, Potions.STRONG_HEALING }, aspect(HEAL, 3), aspect(LIFE, 1));
        family(file, new Potion[] { Potions.HARMING, Potions.STRONG_HARMING }, aspect(DEATH, 3), aspect(VENOM, 1));
        family(file, new Potion[] { Potions.SWIFTNESS, Potions.LONG_SWIFTNESS, Potions.STRONG_SWIFTNESS },
                aspect(MOVEMENT, 3), aspect(AIR, 1));
        family(file, new Potion[] { Potions.STRENGTH, Potions.LONG_STRENGTH, Potions.STRONG_STRENGTH },
                aspect(STRENGTH, 3), aspect(WRATH, 1));
        family(file, new Potion[] { Potions.REGENERATION, Potions.LONG_REGENERATION, Potions.STRONG_REGENERATION },
                aspect(LIFE, 3), aspect(HEAL, 1));
        family(file, new Potion[] { Potions.POISON, Potions.LONG_POISON, Potions.STRONG_POISON },
                aspect(VENOM, 3));
        family(file, new Potion[] { Potions.FIRE_RESISTANCE, Potions.LONG_FIRE_RESISTANCE },
                aspect(FIRE, 2), aspect(ARMOUR, 2));
        family(file, new Potion[] { Potions.NIGHT_VISION, Potions.LONG_NIGHT_VISION },
                aspect(SENSES, 3), aspect(LIGHT, 1));
        family(file, new Potion[] { Potions.INVISIBILITY, Potions.LONG_INVISIBILITY },
                aspect(SENSES, 2), aspect(VACUUM, 2));
    }

    /** Gives a potion and its longer and stronger forms the same aspects. */
    private static void family(FileBuilder<Potion> file, Potion[] potions, AspectStack... aspects) {
        for (Potion potion : potions) {
            file.entry(potion, aspects);
        }
    }
}
