package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;

import net.minecraft.data.PackOutput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's aspect values for vanilla enchantments, the parts enchanted items and books carry. An
 * enchantment gives the same aspects at every level.
 *
 * <p>
 * TODO: these are starter values to try out scanning.
 */
public class ArcanaEnchantmentAspectProvider extends RegistryAspectProvider<Enchantment> {

    public ArcanaEnchantmentAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID, ENCHANTMENTS);
    }

    @Override
    protected void addAspects() {
        file("vanilla")
                .entry(Enchantments.SHARPNESS, aspect(WEAPON, 3), aspect(MANA, 1))
                .entry(Enchantments.FIRE_ASPECT, aspect(FIRE, 3), aspect(WEAPON, 1))
                .entry(Enchantments.MOB_LOOTING, aspect(GREED, 2), aspect(DEATH, 1))
                .entry(Enchantments.ALL_DAMAGE_PROTECTION, aspect(ARMOUR, 3), aspect(MANA, 1))
                .entry(Enchantments.BLOCK_EFFICIENCY, aspect(MINING, 3), aspect(MANA, 1))
                .entry(Enchantments.BLOCK_FORTUNE, aspect(GREED, 3), aspect(MINING, 1))
                .entry(Enchantments.SILK_TOUCH, aspect(MINING, 2), aspect(FABRIC, 2))
                .entry(Enchantments.UNBREAKING, aspect(ORDER, 2), aspect(TOOL, 2))
                .entry(Enchantments.MENDING, aspect(HEAL, 3), aspect(MANA, 2))
                .entry(Enchantments.FLAMING_ARROWS, aspect(FIRE, 3), aspect(WEAPON, 1))
                .entry(Enchantments.BINDING_CURSE, aspect(IMPRISON, 3), aspect(ELDRITCH, 1))
                .entry(Enchantments.VANISHING_CURSE, aspect(VACUUM, 3), aspect(ELDRITCH, 1));
    }
}
