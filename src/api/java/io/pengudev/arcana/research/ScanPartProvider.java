package io.pengudev.arcana.research;

import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * Finds the parts of an item stack: the things its NBT says it carries, which are scanned along with
 * the item. Arcana's own providers give the stack's potion type and its enchantments, stored or
 * applied. Register more with {@link io.pengudev.arcana.event.RegisterScanPartsEvent}.
 *
 * <p>
 * A part is a {@link ScanTarget} of any type, and gives the research points and aspects that target
 * has: a spawn egg could give its {@linkplain ScanTarget#of(net.minecraft.world.entity.EntityType)
 * kind of entity}, and a filled tank the item or block it holds. When the stack is scanned, each part
 * is recorded as scanned on its own, so it gives its points only the first time it is scanned, on
 * whatever stack. A stack's aspects, as {@link io.pengudev.arcana.module.AspectAPI#getAspectsForStack}
 * gives them, are its item's aspects plus those of all its parts.
 *
 * <p>
 * Providers are called on both sides, often (every frame for an item the scanner is over), so they
 * should only read the stack, and quickly.
 */
@FunctionalInterface
public interface ScanPartProvider {

    /**
     * Adds the parts of a stack.
     *
     * @param stack the stack; never empty, and not to be changed
     * @param parts takes each part. Adding the stack's own item, or the same part twice, does nothing.
     */
    void addParts(ItemStack stack, Consumer<ScanTarget> parts);
}
