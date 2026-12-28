package io.pengudev.arcana.common.recipe;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class FilteredLabelRecipe extends CustomRecipe {

    public FilteredLabelRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static @Nullable Aspect aspect(CraftingContainer grid) {
        int labels = 0;
        Aspect aspect = null;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ArcanaItems.JAR_LABEL.get()) && JarLabelItem.getAspect(stack) == null) {
                labels++;
            } else if (stack.is(ArcanaItems.PHIAL.get()) && aspect == null && !PhialItem.isEmpty(stack)) {
                aspect = PhialItem.getAspect(stack);
            } else {
                return null;
            }
        }
        return labels == 1 ? aspect : null;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return aspect(grid) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        Aspect aspect = aspect(grid);
        return aspect == null ? ItemStack.EMPTY : ArcanaItems.JAR_LABEL.get().of(aspect);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(grid);
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.is(ArcanaItems.PHIAL.get())) {
                remaining.set(i, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ArcanaRecipes.FILTERED_LABEL.get();
    }
}
