package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class WrappedArcaneRecipe<R extends CraftingRecipe> implements ArcaneRecipe {

    private final R crafting;
    private final AspectList visCost;
    private final List<ResourceLocation> knowledge;

    protected WrappedArcaneRecipe(R crafting, AspectList visCost, List<ResourceLocation> knowledge) {
        this.crafting = crafting;
        this.visCost = visCost;
        this.knowledge = List.copyOf(knowledge);
    }

    public R crafting() {
        return crafting;
    }

    @Override
    public AspectList visCost() {
        return visCost;
    }

    @Override
    public List<ResourceLocation> knowledge() {
        return knowledge;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return crafting.matches(grid, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        return crafting.assemble(grid, registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return crafting.canCraftInDimensions(width, height);
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return crafting.getResultItem(registries);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
        return crafting.getRemainingItems(grid);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return crafting.getIngredients();
    }

    @Override
    public ResourceLocation getId() {
        return crafting.getId();
    }

    @Override
    public String getGroup() {
        return crafting.getGroup();
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public RecipeType<?> getType() {
        return ArcanaRecipes.ARCANE_CRAFTING.get();
    }
}
