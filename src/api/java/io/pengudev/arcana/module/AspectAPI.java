package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * API module for registering and interacting with aspects
 */
public interface AspectAPI {

    @Nullable
    Aspect get(ResourceLocation id);

    @Nullable
    ResourceLocation getKey(Aspect aspect);

    <T extends Aspect> T register(ResourceLocation id, T aspect);

    Iterable<Aspect> getWithoutPrimalsOrSins();

    Iterable<Aspect> getWithoutEmpty();

    Aspect getCompoundFromParts(Aspect aspect1, Aspect aspect2);

    /**
     * Returns the aspects an item is made of.
     *
     * <p>
     * Values come from the {@code arcana/item_aspects} datapack files. Items without an entry get
     * aspects worked out from their recipes, if that is turned on in the config. On a client, the
     * values are the ones the server last sent.
     *
     * @param stack the item to look up
     * @return the item's aspects, or {@link AspectList#EMPTY} if it has none
     */
    AspectList getAspectsForStack(ItemStack stack);
}
