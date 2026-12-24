package io.pengudev.arcana.aspect;

import net.minecraft.world.item.ItemStack;

/**
 * An item whose stacks carry their own aspects, such as an essence, instead of having them from the
 * {@code arcana/item_aspects} data files. {@link io.pengudev.arcana.module.AspectAPI#getAspectsForStack} returns
 * what {@link #getAspects} says, and nothing else: no data entry, recipe or stack part is added.
 */
public interface AspectCarrier {

    /**
     * Returns the aspects the stack carries.
     *
     * @param stack a stack of this item; not to be changed
     * @return its aspects, or {@link AspectList#EMPTY} if it carries none
     */
    AspectList getAspects(ItemStack stack);

    /**
     * Returns whether stacks of this item can be scanned.
     *
     * <p>
     * A scannable carrier is scanned as its item alone, with no stack parts, and its first scan gives the aspects
     * the scanned stack carries as research points, rounded up to whole numbers. The scan is recorded for the item,
     * not the stack: once a player has scanned one stack, scanning another, even one carrying other aspects, gives
     * nothing more. Scan a stack through {@link io.pengudev.arcana.module.ScanAPI#scan(
     * net.minecraft.server.level.ServerPlayer, ItemStack)} for its carried points;
     * {@link io.pengudev.arcana.module.ScanAPI#getPoints(io.pengudev.arcana.research.ScanTarget)} only knows the
     * item's aspect data.
     *
     * <p>
     * A carrier that isn't scannable has nothing to scan: the scanner passes over it and it gives no points.
     *
     * @return {@code true} if stacks of this item can be scanned
     */
    boolean scannable();
}
