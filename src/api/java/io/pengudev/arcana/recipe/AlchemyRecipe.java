package io.pengudev.arcana.recipe;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

/**
 * A recipe made in a boiling crucible: a catalyst item, added to a crucible holding enough of each of the recipe's
 * aspects, becomes the result, using up those aspects. Only players who know its knowledge can make it.
 *
 * <p>
 * Arcana reads them from datapacks as {@code arcana:alchemy}:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:alchemy",
 *   "catalyst": {"item": "minecraft:iron_ingot"},
 *   "aspects": [{"aspect": "arcana:order", "amount": 5}, {"aspect": "arcana:earth", "amount": 2}],
 *   "result": {"item": "arcana:thaumium_ingot", "count": 1},
 *   "knowledge": ["arcana:alchemy"]
 * }
 * }</pre>
 *
 * The catalyst is an ingredient, as in crafting recipes, so it can be a tag. A recipe needs at least one aspect,
 * each with an amount above 0; any aspect will do, not only primals. The result can have {@code nbt}. A player must
 * know every {@code knowledge} entry to make it.
 *
 * <p>
 * As a {@link Recipe}, the container's first slot holds the catalyst, and {@link #matches} checks only that: check
 * the crucible's aspects with {@link #hasAspects}.
 */
public interface AlchemyRecipe extends Recipe<Container> {

    /** The id of the alchemy recipe type. */
    ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath(ArcanaAPI.MOD_ID, "alchemy");

    /** Returns the item that's turned into the result. */
    Ingredient catalyst();

    /** Returns the aspects making it uses up from the crucible. Never empty. */
    AspectList aspects();

    /** Returns the knowledge a player must have all of to make it. */
    List<ResourceLocation> knowledge();

    /** Returns whether the contents hold at least as much of each of the recipe's aspects as it needs. */
    default boolean hasAspects(AspectList contents) {
        for (AspectStack needed : aspects()) {
            if (contents.get(needed.getAspect()) < needed.getAmount()) {
                return false;
            }
        }
        return true;
    }
}
