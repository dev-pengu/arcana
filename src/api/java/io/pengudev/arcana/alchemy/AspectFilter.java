package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * An item that filters essentia to one aspect when put in a filter slot, as an aspect crystal does in an essentia
 * pump, valve or conduit. Filter slots take items in the {@code arcana:aspect_crystals} item tag; one in the tag
 * that isn't an {@code AspectFilter} filters nothing.
 */
public interface AspectFilter {

    /**
     * Returns the aspect a stack of this item lets through.
     *
     * @param stack a stack of this item; not to be changed
     * @return the aspect, or {@code null} to let any through
     */
    @Nullable
    Aspect getFilterAspect(ItemStack stack);

    /** The aspect a filter slot's stack lets through, or {@code null} for any: empty, or not a filter. */
    static @Nullable Aspect of(ItemStack stack) {
        return stack.getItem() instanceof AspectFilter filter ? filter.getFilterAspect(stack) : null;
    }
}
