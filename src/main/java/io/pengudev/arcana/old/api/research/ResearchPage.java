// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.research;
//
// import io.pengudev.arcana.api.essence.EssenceStack;
// import io.pengudev.arcana.api.recipe.ArcaneRecipe;
// import io.pengudev.arcana.api.recipe.CrucibleRecipe;
// import io.pengudev.arcana.api.recipe.InfusionEnchantmentRecipe;
// import io.pengudev.arcana.api.recipe.InfusionRecipe;
// import io.pengudev.arcana.common.util.RecipeUtil;
// import lombok.Getter;
// import lombok.Setter;
// import net.minecraft.client.Minecraft;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.item.crafting.CraftingRecipe;
//
//
// import java.util.List;
//
// @Getter
// public class ResearchPage {
//     private PageFormat format;
//     private String text;
//     @Setter
//     private ResourceLocation research;
//     private ResourceLocation image;
//     private List<EssenceStack> essences;
//     public Object recipe;
//     public ItemStack recipeOutput;
//
//     public ResearchPage simpleText(String text) {
//         this.format = PageFormat.TEXT;
//         this.text = text;
//         return this;
//     }
//
//     public ResearchPage researchDependentText(ResourceLocation researchId, String text) {
//         this.format = PageFormat.TEXT_CONCEALED;
//         this.text = text;
//         this.research = researchId;
//         return this;
//     }
//
//     public ResearchPage vanillaRecipe(CraftingRecipe recipe) {
//         this.format = PageFormat.VANILLA_RECIPE;
//         this.recipe = recipe;
//         this.recipeOutput = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
//         return this;
//     }
//
//     public ResearchPage vanillaRecipe(CraftingRecipe[] recipe) {
//         this.format = PageFormat.VANILLA_RECIPE;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage arcaneRecipe(ArcaneRecipe[] recipe) {
//         this.format = PageFormat.ARCANE_RECIPE;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage crucibleRecipe(CrucibleRecipe[] recipe) {
//         this.format = PageFormat.CRUCIBLE_RECIPE;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage infusionRecipe(InfusionRecipe[] recipe) {
//         this.format = PageFormat.INFUSION_RECIPE;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage compoundRecipe(List<?> recipe) {
//         this.format = PageFormat.COMPOUND_RECIPE;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage arcaneRecipe(ArcaneRecipe recipe) {
//         this.format = PageFormat.ARCANE_RECIPE;
//         this.recipe = recipe;
//         this.recipeOutput = recipe.getRecipeOutput();
//         return this;
//     }
//
//     public ResearchPage crucibleRecipe(CrucibleRecipe recipe) {
//         this.format = PageFormat.CRUCIBLE_RECIPE;
//         this.recipe = recipe;
// //        this.recipeOutput = recipe.getRecipeOutput();
//         return this;
//     }
//
//     public ResearchPage smeltingRecipe(ItemStack input) {
//         this.format = PageFormat.SMELTING;
//         this.recipe = input;
//         RecipeUtil.smeltingRecipeFromInput(input, Minecraft.getInstance().level).ifPresent(recipe ->
//                 this.recipeOutput = recipe.getResultItem(Minecraft.getInstance().level.registryAccess()));
//         return this;
//     }
//
//     public ResearchPage infusionRecipe(InfusionRecipe recipe) {
//         this.format = PageFormat.INFUSION_RECIPE;
//         this.recipe = recipe;
// //        if (recipe.getRecipeOutput() instanceof ItemStack) {
// //            this.recipeOutput = (ItemStack) recipe.getRecipeOutput();
// //        } else {
// //            this.recipeOutput = recipe.getRecipeOutput();
// //        }
//         return this;
//     }
//
//     public ResearchPage infusionEnchantment(InfusionEnchantmentRecipe recipe) {
//         this.format = PageFormat.INFUSION_ENCHANTING;
//         this.recipe = recipe;
//         return this;
//     }
//
//     public ResearchPage image(ResourceLocation image, String caption) {
//         this.format = PageFormat.IMAGE;
//         this.image = image;
//         this.text = caption;
//         return this;
//     }
//
//     public ResearchPage essencePage(List<EssenceStack> essences) {
//         this.format = PageFormat.ESSENCE;
//         this.essences = essences;
//         return this;
//     }
//
//     public enum PageFormat {
//         TEXT,
//         TEXT_CONCEALED,
//         IMAGE,
//         CRUCIBLE_RECIPE,
//         ARCANE_RECIPE,
//         ESSENCE,
//         VANILLA_RECIPE,
//         INFUSION_RECIPE,
//         COMPOUND_RECIPE,
//         INFUSION_ENCHANTING,
//         SMELTING
//     }
// }
