// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.util;
//
// import net.minecraft.world.SimpleContainer;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.item.crafting.AbstractCookingRecipe;
// import net.minecraft.world.item.crafting.RecipeManager;
// import net.minecraft.world.item.crafting.RecipeType;
// import net.minecraft.world.item.crafting.SmeltingRecipe;
// import net.minecraft.world.level.Level;
//
// import java.util.Optional;
//
// public class RecipeUtil {
//
//     public static Optional<SmeltingRecipe> smeltingRecipeFromInput(ItemStack input, Level level) {
//         RecipeManager recipeManager = level.getRecipeManager();
//
//         return recipeManager.getRecipeFor(RecipeType.SMELTING, new SimpleContainer(input), level);
//     }
// }
