package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Works out the aspects of items that have no datapack entry, from the recipes that make them.
 *
 * <p>
 * An item made by a recipe is worth what its ingredients are worth, divided by how many the
 * recipe makes, times the retention factor (a little is lost in crafting), rounded down. For each
 * ingredient that accepts several items, the cheapest item with known aspects counts. If an
 * ingredient leaves something behind, such as the bucket from a water bucket, that item's aspects
 * are taken off.
 *
 * <p>
 * The calculation works in rounds. Each round prices every recipe it can using only the values
 * known when the round started, and each item takes the cheapest result. Rounds repeat until one
 * finds nothing new. Because an item's value is never changed once set, recipe loops (ingot to block
 * to ingot) can't feed back into themselves, and the result doesn't depend on recipe order.
 *
 * <p>
 * Recipes are skipped if they make nothing, are "special" (fireworks, map cloning and the like),
 * or have no ingredients the recipe exposes, which includes smithing recipes.
 */
final class RecipeAspectCalculator {

    private RecipeAspectCalculator() {}

    /**
     * Works out values for items with none.
     *
     * @param known          the values from datapack entries; never changed by this method. An empty list
     *                       counts as known.
     * @param recipes        every loaded recipe
     * @param registryAccess used to read recipe results
     * @param retention      how much of the ingredients' aspects the result keeps, from 0 to 1
     * @return the new values, by item; does not include anything in {@code known}
     */
    static Map<Item, AspectList> calculate(Map<Item, AspectList> known, RecipeManager recipes,
                                           RegistryAccess registryAccess, float retention) {
        List<Candidate> pending = candidates(known, recipes, registryAccess);
        Map<Item, AspectList> values = new HashMap<>(known);
        Map<Item, AspectList> derived = new HashMap<>();

        int rounds = 0;
        while (true) {
            Map<Item, AspectList> found = new HashMap<>();
            for (Iterator<Candidate> it = pending.iterator(); it.hasNext();) {
                Candidate candidate = it.next();
                if (values.containsKey(candidate.output())) {
                    it.remove(); // priced in an earlier round
                    continue;
                }
                AspectList value = candidate.price(values, retention);
                if (value != null) {
                    found.merge(candidate.output(), value, RecipeAspectCalculator::cheaper);
                }
            }
            if (found.isEmpty()) {
                break;
            }
            values.putAll(found);
            derived.putAll(found);
            rounds++;
        }

        ArcanaMod.log().info("Worked out aspects for {} item(s) from recipes in {} round(s)",
                derived.size(), rounds);
        return derived;
    }

    /** Collects the recipes that make an item with no value, sorted by id for a stable order. */
    private static List<Candidate> candidates(Map<Item, AspectList> known, RecipeManager recipes,
                                              RegistryAccess registryAccess) {
        List<Candidate> candidates = new ArrayList<>();
        for (Recipe<?> recipe : recipes.getRecipes()) {
            try {
                if (recipe.isSpecial()) {
                    continue;
                }
                ItemStack result = recipe.getResultItem(registryAccess);
                if (result.isEmpty() || known.containsKey(result.getItem())) {
                    continue;
                }
                List<ItemStack[]> ingredients = new ArrayList<>();
                for (Ingredient ingredient : recipe.getIngredients()) {
                    ItemStack[] options = ingredient.getItems();
                    if (options.length > 0) {
                        ingredients.add(options);
                    }
                }
                if (!ingredients.isEmpty()) {
                    candidates.add(new Candidate(recipe.getId(), result.getItem(), result.getCount(), ingredients));
                }
            } catch (RuntimeException e) {
                // Some modded recipes can't report their result or ingredients outside a crafting grid.
                ArcanaMod.log().debug("Skipping recipe {} for aspect calculation", recipe.getId(), e);
            }
        }
        candidates.sort(Comparator.comparing(Candidate::id));
        return candidates;
    }

    /** Returns whichever list has the smaller total, preferring {@code first} on a tie. */
    private static AspectList cheaper(AspectList first, AspectList second) {
        return second.total() < first.total() ? second : first;
    }

    /**
     * A recipe that might give an item its value.
     *
     * @param ingredients for each ingredient slot, the items it accepts
     */
    private record Candidate(ResourceLocation id, Item output, int count, List<ItemStack[]> ingredients) {

        /** Prices the recipe from known values, or returns {@code null} if an ingredient has none. */
        AspectList price(Map<Item, AspectList> values, float retention) {
            AspectList total = AspectList.EMPTY;
            for (ItemStack[] options : ingredients) {
                AspectList best = null;
                for (ItemStack option : options) {
                    AspectList value = values.get(option.getItem());
                    if (value == null) {
                        continue;
                    }
                    ItemStack remainder = option.getCraftingRemainingItem();
                    if (!remainder.isEmpty()) {
                        value = value.subtract(values.getOrDefault(remainder.getItem(), AspectList.EMPTY));
                    }
                    if (best == null || value.total() < best.total()) {
                        best = value;
                    }
                }
                if (best == null) {
                    return null;
                }
                total = total.add(best);
            }
            return total.isEmpty() ? AspectList.EMPTY : total.multiply(retention / count).floor();
        }
    }
}
