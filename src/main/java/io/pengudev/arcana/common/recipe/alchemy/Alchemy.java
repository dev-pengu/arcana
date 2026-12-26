package io.pengudev.arcana.common.recipe.alchemy;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.recipe.RecipeKnowledge;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/** Finding the alchemy recipe a catalyst makes in a crucible. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Alchemy {

    public static @Nullable AlchemyRecipe find(Level level, ItemStack catalyst, AspectList contents, Player player) {
        for (AlchemyRecipe recipe : level.getRecipeManager().getRecipesFor(ArcanaRecipes.ALCHEMY.get(),
                new SimpleContainer(catalyst), level)) {
            if (recipe.hasAspects(contents) && knows(player, recipe)) {
                return recipe;
            }
        }
        return null;
    }

    public static int timesAffordable(AlchemyRecipe recipe, AspectList contents) {
        int times = Integer.MAX_VALUE;
        for (AspectStack needed : recipe.aspects()) {
            float have = contents.get(needed.getAspect());
            times = Math.min(times, (int) Math.floor(have / needed.getAmount() + 1.0E-4F));
        }
        return times == Integer.MAX_VALUE ? 0 : times;
    }

    public static boolean knows(Player player, AlchemyRecipe recipe) {
        return RecipeKnowledge.knowsAll(player, recipe.knowledge());
    }
}
