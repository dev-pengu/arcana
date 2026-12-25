package io.pengudev.arcana.recipe;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

/**
 * A recipe made at the arcane crafting table: a 3x3 crafting recipe that also costs primal vis, taken from the
 * casting device in the table's device slot, and that only players who know its knowledge can make.
 *
 * <p>
 * Arcana reads them from datapacks as {@code arcana:arcane_crafting_shaped} and
 * {@code arcana:arcane_crafting_shapeless}, written like {@code minecraft:crafting_shaped} and
 * {@code minecraft:crafting_shapeless} with two more fields:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:arcane_crafting_shaped",
 *   "pattern": ["SSS", "SCS", "SSS"],
 *   "key": {"S": {"item": "minecraft:stone"}, "C": {"item": "minecraft:amethyst_shard"}},
 *   "result": {"item": "arcana:arcane_stone", "count": 8},
 *   "vis": [{"aspect": "arcana:earth", "amount": 5}, {"aspect": "arcana:order", "amount": 2}],
 *   "knowledge": ["arcana:arcane_stone"]
 * }
 * }</pre>
 *
 * Each {@code vis} entry names one of the six primals. {@code "vis_all": 5} costs 5 of every primal; a
 * {@code vis} entry beside it replaces that amount for its primal, so {@code "vis_all": 5} with 20 fire costs
 * 20 fire and 5 of the rest. A recipe with no vis needs no device. A player must know every {@code knowledge}
 * entry to make it.
 */
public interface ArcaneRecipe extends Recipe<CraftingContainer> {

    /** The id of the arcane crafting recipe type. */
    ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath(ArcanaAPI.MOD_ID, "arcane_crafting");

    /** Returns the vis of each primal making it takes from the device. Empty if it needs none. */
    AspectList visCost();

    /** Returns the knowledge a player must have all of to make it. */
    List<ResourceLocation> knowledge();
}
