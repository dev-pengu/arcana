package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * The filtered jar label recipe as the recipe viewers show it. It's a special recipe, its result read from the
 * phial, so they can't list it themselves; this gives them a plain shapeless recipe for each aspect instead: a jar
 * label and a full phial of the aspect make a label filtered to it. They are for showing only, never crafted.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FilteredLabelDisplays {

    /** One display recipe per aspect, in registration order. */
    public static List<ShapelessRecipe> recipes() {
        List<ShapelessRecipe> recipes = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            ResourceLocation aspectId = aspect.id();
            if (aspectId == null) {
                continue;
            }
            NonNullList<Ingredient> inputs = NonNullList.of(Ingredient.EMPTY,
                    Ingredient.of(ArcanaItems.JAR_LABEL.get()), Ingredient.of(phial(aspect)));
            recipes.add(new ShapelessRecipe(id(aspectId), "", CraftingBookCategory.MISC,
                    ArcanaItems.JAR_LABEL.get().of(aspect), inputs));
        }
        return recipes;
    }

    /** The full phial a display recipe shows for the aspect. */
    public static ItemStack phial(Aspect aspect) {
        return ArcanaItems.PHIAL.get().of(aspect, PhialItem.CAPACITY);
    }

    /** The display recipe's id for the aspect, under {@code arcana:filtered_jar_label/}. */
    public static ResourceLocation id(ResourceLocation aspectId) {
        return Constants.resource("filtered_jar_label/" + aspectId.getNamespace() + "/" + aspectId.getPath());
    }
}
