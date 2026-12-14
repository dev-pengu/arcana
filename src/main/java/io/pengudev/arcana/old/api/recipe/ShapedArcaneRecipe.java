// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.recipe;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.ArcanaApi;
// import io.pengudev.arcana.api.essence.EssenceList;
// import io.pengudev.arcana.common.setup.registry.RecipeRegistry;
// import java.util.ArrayList;
// import java.util.Iterator;
// import lombok.Getter;
// import net.minecraft.core.NonNullList;
// import net.minecraft.core.RegistryAccess;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.item.crafting.Ingredient;
// import net.minecraft.world.item.crafting.RecipeSerializer;
// import net.minecraft.world.item.crafting.RecipeType;
// import net.minecraft.world.level.Level;
// import net.minecraftforge.registries.ForgeRegistries;
// import org.jetbrains.annotations.NotNull;
//
// import java.util.Objects;
//
// @Getter
// public class ShapedArcaneRecipe implements ArcaneRecipe {
//     private static final int MAX_WIDTH = 3;
//     private static final int MAX_HEIGHT = 3;
//
//     private final ResourceLocation id;
//     final int width;
//     final int height;
//     final NonNullList<Ingredient> recipeItems;
//     final ItemStack result;
//     final EssenceList essences;
//     final ResourceLocation researchKey;
//     boolean mirrored;
//
//     public ShapedArcaneRecipe(ResourceLocation id, int width, int height, NonNullList<Ingredient> recipeItems, ItemStack result, EssenceList essences, ResourceLocation researchKey, boolean mirrored) {
//         this.id = id;
//         this.width = width;
//         this.height = height;
//         this.recipeItems = recipeItems;
//         this.result = result;
//         this.essences = essences;
//         this.researchKey = researchKey;
//         this.mirrored = mirrored;
//     }
//
//     public ShapedArcaneRecipe(ResourceLocation id, int width, int height, NonNullList<Ingredient> recipeItems, ItemStack result, EssenceList essences, ResourceLocation researchKey) {
//         this(id, width, height, recipeItems, result, essences, researchKey, false);
//     }
//
//     public ItemStack getRecipeOutput() { return this.result; }
//
//     @Override
//     public EssenceList getEssences(ArcaneCraftingContainer container) {
//         return null;
//     }
//
//     @Override
//     public boolean matches(ArcaneCraftingContainer inventory, Level level) {
//         if (this.researchKey != null && !ArcanaApi.internalMethodHandler.isResearchComplete(inventory.getPlayer().getUUID(), this.researchKey)) {
//             return false;
//         } else {
//             for (int x = 0; x <= MAX_WIDTH - this.width; ++x) {
//                 for (int y = 0; y <= MAX_HEIGHT - this.height; ++y) {
//                     if (this.checkMatch(inventory, x, y, false)) {
//                         return true;
//                     }
//
//                     if (this.mirrored && this.checkMatch(inventory, x, y, true)) {
//                         return true;
//                     }
//                 }
//             }
//             return false;
//         }
//     }
//
//     private boolean checkMatch(ArcaneCraftingContainer inventory, int startX, int startY, boolean mirrored) {
//         for (int x = 0; x < MAX_WIDTH; ++x) {
//             for (int y = 0; y < MAX_HEIGHT; ++y) {
//                 int subX = x - startX;
//                 int subY = y - startY;
//                 Object target = null;
//                 if (subX >= 0 && subY >= 0 && subX < this.width && subY < this.height) {
//                     if (mirrored) {
//                         target = recipeItems.get(this.width - subX - 1 + subY * this.width);
//                     } else {
//                         target = recipeItems.get(subX + subY * this.width);
//                     }
//                 }
//
//                 ItemStack slot = inventory.getItem(x + y * inventory.getWidth());
//                 if (target instanceof ItemStack stack) {
//                     if (!stack.is(slot.getItem())) {
//                         return false;
//                     }
//                 } else if (!(target instanceof ArrayList<?> list)) {
//                     if (target == null && slot != null) {
//                         return false;
//                     }
//                 } else {
//                     boolean matched = false;
//
//                     ItemStack stack;
//                     for (Iterator<ItemStack> i = ((ArrayList<ItemStack>) target).iterator(); i.hasNext(); matched = matched || slot.is(stack.getItem())) {
//                         stack = i.next();
//                     }
//
//                     if (!matched) {
//                         return false;
//                     }
//                 }
//             }
//         }
//         return true;
//     }
//
//     @Override
//     public ItemStack assemble(ArcaneCraftingContainer inventory, RegistryAccess registryManager) {
//         return this.getResultItem(registryManager).copy();
//     }
//
//     @Override
//     public boolean canCraftInDimensions(int pWidth, int pHeight) {
//         return pWidth >= this.width && pHeight >= this.height;
//     }
//
//     @Override
//     public @NotNull ItemStack getResultItem(@NotNull RegistryAccess registryManager) {
//         return ItemStack.EMPTY;
//     }
//
//     public @NotNull RecipeSerializer<?> getSerializer() {
//         return RecipeRegistry.SHAPED_ARCANE_RECIPE_SERIALIZER.get();
//     }
//
//     @Override
//     public @NotNull RecipeType<?> getType() {
//         return Objects.requireNonNull(ForgeRegistries.RECIPE_TYPES.getValue(ArcanaMod.rl(RecipeRegistry.SHAPED_ARCANE_CRAFTING_ID)));
//     }
//
//
//     public int getRecipeWidth() {
//         return this.width;
//     }
//
//     public int getRecipeHeight() {
//         return this.height;
//     }
// }
