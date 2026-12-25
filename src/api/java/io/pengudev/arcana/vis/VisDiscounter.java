package io.pengudev.arcana.vis;

import io.pengudev.arcana.aspect.PrimalAspect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Worn gear that lowers the vis its wearer spends with a casting device. Put it on an item worn in an armour slot,
 * or in a Curios slot when Curios is installed. Each piece worn adds its discount to the device's own and every
 * other piece's, as {@link VisDiscount} combines them.
 */
public interface VisDiscounter {

    /**
     * Returns how much less of the primal the wearer spends while wearing the stack, e.g.
     * {@code VisDiscount.additive(0.05F)} for 5% off, added to the other additive discounts.
     */
    VisDiscount visDiscount(ItemStack stack, LivingEntity wearer, PrimalAspect primal);
}
